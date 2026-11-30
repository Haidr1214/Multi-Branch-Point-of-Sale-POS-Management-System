package com.pos.business.service.impl;

import com.pos.business.service.ConnectivityService;
import com.pos.data.offline.ConnectivityChecker;

/** {@link ConnectivityService} backed by the data layer's {@link ConnectivityChecker}. */
public class ConnectivityServiceImpl implements ConnectivityService {
    private final ConnectivityChecker checker;

    public ConnectivityServiceImpl(ConnectivityChecker checker) {
        this.checker = checker;
    }

    @Override
    public boolean isDatabaseReachable() {
        return checker.isReachable();
    }
}
