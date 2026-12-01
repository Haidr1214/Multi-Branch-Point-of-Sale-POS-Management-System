package com.pos.presentation.util;

/** Implemented by controllers that must release resources (for example unsubscribe from events) when their screen closes. */
public interface Disposable {
    void dispose();
}
