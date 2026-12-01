package com.pos.business.event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Subject of the Observer pattern: services publish events, subscribed listeners are notified. */
public class EventPublisher {
    private final List<DataChangeListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(DataChangeListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void unsubscribe(DataChangeListener l) {
        listeners.remove(l);
    }

    /** Notifies all listeners; a failing listener never stops the others. */
    public void publish(DataChangeEvent e) {
        for (DataChangeListener l : listeners) {
            try {
                l.onChange(e);
            } catch (RuntimeException ex) {
                System.err.println("[POS] listener failed: " + ex);
            }
        }
    }

    /** @return number of subscribed listeners */
    public int listenerCount() { return listeners.size(); }
}
