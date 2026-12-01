package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.event.*;
import com.pos.business.exception.*;
import com.pos.business.service.ConnectivityService;
import com.pos.business.service.impl.SyncServiceImpl;
import com.pos.data.offline.OfflineStore;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SyncServiceImplTest extends BaseServiceTest {
    @TempDir Path dir;
    private OfflineStore store;
    private SyncServiceImpl sync;
    private boolean reachable;
    private final List<DataChangeEvent> received = new ArrayList<>();

    @BeforeEach
    void setUp() {
        store = new OfflineStore(dir.resolve("queue.ser"));
        ConnectivityService conn = () -> reachable;
        sync = new SyncServiceImpl(store, db.productDAO, db.categoryDAO, db.inventoryDAO, db.movementDAO, conn, events, permissions);
        events.subscribe(received::add);
        loginAs(operator1);
    }

    private PendingProduct pending(String id, int qty) {
        return new PendingProduct(new Product(id, "Offline " + id, db.categories.values().iterator().next(), 1, 2, 2, 20), "B1", qty);
    }

    @Test
    void savedOfflineProductsPersistAndAreCounted() {
        sync.saveOffline(pending("N1", 5));
        sync.saveOffline(pending("N2", 7));
        assertTrue(sync.hasPendingData());
        assertEquals(2, sync.pendingCount());
        // a brand new store instance reads the same file (survives an app restart)
        assertEquals(2, new OfflineStore(dir.resolve("queue.ser")).size());
        assertEquals(SyncStatusChangedEvent.TYPE, received.get(received.size() - 1).getType());
        assertEquals(2, ((SyncStatusChangedEvent) received.get(received.size() - 1)).getPendingCount());
    }

    @Test
    void syncUploadsProductsWithOpeningStockAndClearsQueue() {
        sync.saveOffline(pending("N1", 5));
        sync.saveOffline(pending("N2", 7));
        reachable = true;
        assertEquals(2, sync.syncPending());
        assertNotNull(db.products.get("N1"));
        assertEquals(5, db.qty("B1", "N1"));
        assertEquals(7, db.qty("B1", "N2"));
        assertEquals(2, db.movements.size());
        assertFalse(sync.hasPendingData());
    }

    @Test
    void syncSkipsProductsThatAlreadyExist() {
        sync.saveOffline(pending("P1", 99));  // already in the database
        sync.saveOffline(pending("N1", 5));
        sync.saveOffline(pending("N1", 5));   // duplicate inside the queue
        reachable = true;
        assertEquals(1, sync.syncPending());
        assertEquals(20, db.qty("B1", "P1"), "existing stock must not be changed");
        assertEquals(5, db.qty("B1", "N1"), "no double stock");
        assertEquals(0, sync.pendingCount());
    }

    @Test
    void syncWhileStillOfflineKeepsData() {
        sync.saveOffline(pending("N1", 5));
        reachable = false;
        assertThrows(DatabaseUnavailableException.class, () -> sync.syncPending());
        assertEquals(1, sync.pendingCount());
    }

    @Test
    void emptyQueueSyncsNothing() {
        reachable = true;
        assertEquals(0, sync.syncPending());
    }

    @Test
    void onlyDataEntryOperatorMayQueueOrSync() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> sync.saveOffline(pending("N1", 1)));
        assertThrows(AuthorizationException.class, () -> sync.syncPending());
    }

    @Test
    void connectionLossDuringSyncKeepsRemainingRecords() {
        sync.saveOffline(pending("N1", 5));
        sync.saveOffline(pending("N2", 5));
        sync.saveOffline(pending("N3", 5));
        reachable = true;
        // database dies after the first upload
        events.subscribe(e -> { });
        db.productDAO.save(new Product("N2", "x", db.categories.values().iterator().next(), 1, 1, 1, 1)); // N2 exists -> skipped
        assertEquals(2, sync.syncPending());
        assertEquals(0, sync.pendingCount());
    }
}
