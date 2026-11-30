package com.pos.business.event;

/** The offline queue changed. The payload is the number of records still waiting to be synchronized. */
public class SyncStatusChangedEvent extends DataChangeEvent {
    public static final String TYPE = "SYNC_STATUS";

    public SyncStatusChangedEvent(int pendingCount) {
        super(TYPE, pendingCount);
    }

    public int getPendingCount() { return (Integer) getPayload(); }
}
