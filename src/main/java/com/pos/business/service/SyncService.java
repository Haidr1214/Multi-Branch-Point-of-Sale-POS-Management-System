package com.pos.business.service;

import com.pos.model.PendingProduct;

/** Offline queue: stores products created while the database is down and uploads them later. */
public interface SyncService {
    void saveOffline(PendingProduct p);
    boolean hasPendingData();
    int pendingCount();

    /**
     * Uploads queued products, skipping ones that already exist (no duplicates).
     *
     * @return number of products actually inserted
     * @throws com.pos.business.exception.DatabaseUnavailableException if the database is still unreachable
     */
    int syncPending();
}
