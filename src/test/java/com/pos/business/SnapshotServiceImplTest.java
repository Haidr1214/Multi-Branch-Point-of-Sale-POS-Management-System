package com.pos.business;

import static org.junit.jupiter.api.Assertions.*;

import com.pos.business.exception.*;
import com.pos.business.service.impl.*;
import com.pos.model.*;
import com.pos.testsupport.BaseServiceTest;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SnapshotServiceImplTest extends BaseServiceTest {
    @TempDir Path dir;
    private SnapshotServiceImpl snapshots;

    @BeforeEach
    void setUp() {
        snapshots = new SnapshotServiceImpl(permissions);
        loginAs(manager1);
    }

    private Report sampleReport() {
        Sale s = new Sale();
        s.setSaleId("S1");
        s.setBranchCode("B1");
        s.setCashier((Cashier) cashier1);
        s.setSaleDate(java.time.LocalDateTime.of(2026, 11, 20, 10, 0));
        s.getItems().add(new SaleItem(milk, 2, 2.0));
        s.setTotalAmount(4.4);
        Report r = new Report();
        r.setReportId("R-1");
        r.setType(ReportType.WEEKLY);
        r.setBranchCode("B1");
        r.setFromDate(LocalDate.of(2026, 11, 14));
        r.setToDate(LocalDate.of(2026, 11, 20));
        r.getSales().add(s);
        r.setTotalRevenue(4.4);
        r.getStockData().add(new BranchInventory("B1", milk, 20, 5));
        return r;
    }

    @Test
    void reportSurvivesSerializationRoundTrip() {
        File f = dir.resolve("r.ser").toFile();
        snapshots.saveReport(sampleReport(), f);
        Report back = snapshots.loadReport(f);
        assertEquals("R-1", back.getReportId());
        assertEquals(ReportType.WEEKLY, back.getType());
        assertEquals(1, back.getSales().size());
        assertEquals("Milk", back.getSales().get(0).getItems().get(0).getProduct().getName());
        assertEquals("Dairy", back.getStockData().get(0).getProduct().getCategory().getName());
        assertEquals(4.4, back.getTotalRevenue(), 0.0001);
        assertEquals(LocalDate.of(2026, 11, 20), back.getToDate());
    }

    @Test
    void settingsSurviveRoundTrip() {
        File f = dir.resolve("s.ser").toFile();
        snapshots.saveSettings(new AppSettings(7, 0.17, "Rs "), f);
        AppSettings s = snapshots.loadSettings(f);
        assertEquals(7, s.getLowStockThreshold());
        assertEquals(0.17, s.getTaxRate(), 0.0001);
        assertEquals("Rs ", s.getCurrencySymbol());
    }

    @Test
    void wrongTypeOfSnapshotIsRejected() {
        File f = dir.resolve("s.ser").toFile();
        snapshots.saveSettings(new AppSettings(), f);
        assertThrows(ValidationException.class, () -> snapshots.loadReport(f));
    }

    @Test
    void garbageFileIsRejectedWithoutCrash() throws Exception {
        File f = dir.resolve("junk.ser").toFile();
        Files.writeString(f.toPath(), "this is not a java object stream");
        assertThrows(ValidationException.class, () -> snapshots.loadReport(f));
    }

    @Test
    void missingFileIsRejected() {
        assertThrows(ValidationException.class, () -> snapshots.loadSettings(dir.resolve("none.ser").toFile()));
        assertThrows(ValidationException.class, () -> snapshots.loadSettings(null));
    }

    @Test
    void foreignClassesAreRefusedWhenDeserializing() throws Exception {
        File f = dir.resolve("evil.ser").toFile();
        try (var out = new java.io.ObjectOutputStream(Files.newOutputStream(f.toPath()))) {
            out.writeObject(new java.io.File("/etc/passwd")); // java.io.File is not on the allow-list
        }
        assertThrows(ServiceException.class, () -> snapshots.loadReport(f));
    }

    @Test
    void cashierCannotUseSnapshots() {
        loginAs(cashier1);
        assertThrows(AuthorizationException.class, () -> snapshots.saveReport(sampleReport(), dir.resolve("x.ser").toFile()));
    }
}
