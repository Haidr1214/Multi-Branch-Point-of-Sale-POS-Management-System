package com.pos.business.event;

/** Something changed in the data (stock, synchronization status, ...). Base class of all events. */
public class DataChangeEvent {
    private final String type;
    private final Object payload;

    public DataChangeEvent(String type, Object payload) {
        this.type = type;
        this.payload = payload;
    }

    public String getType() { return type; }
    public Object getPayload() { return payload; }
}
