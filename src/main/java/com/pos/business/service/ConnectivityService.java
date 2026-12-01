package com.pos.business.service;

/** Reports whether the central database can be reached. */
public interface ConnectivityService {
    boolean isDatabaseReachable();
}
