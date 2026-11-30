package com.pos.business.event;

/** Observer interface; implemented by UI controllers that must refresh when data changes. */
public interface DataChangeListener {
    /** Called on the thread that published the event; UI code must switch to the FX thread. */
    void onChange(DataChangeEvent event);
}
