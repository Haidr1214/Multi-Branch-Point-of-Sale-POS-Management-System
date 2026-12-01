package com.pos.data.offline;

import com.pos.data.config.DBConnection;

/** Detects whether the MySQL database can currently be reached. */
public class ConnectivityChecker {
    /** @return true if a connection to the database can be opened */
    public boolean isReachable() {
        return DBConnection.getInstance().testConnection();
    }
}
