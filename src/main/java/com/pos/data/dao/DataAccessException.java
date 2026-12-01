package com.pos.data.dao;

/**
 * Unchecked exception thrown by the data layer when a database operation fails.
 * It records whether the root cause is a connectivity problem so that upper
 * layers can switch to offline behaviour.
 */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final boolean connectivityFailure;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
        this.connectivityFailure = isConnectivityProblem(cause);
    }

    public DataAccessException(String message) {
        super(message);
        this.connectivityFailure = false;
    }

    /** @return true if the database could not be reached */
    public boolean isConnectivityFailure() {
        return connectivityFailure;
    }

    /**
     * Walks the cause chain looking for typical "cannot reach database" errors.
     *
     * @param t the throwable to inspect (may be null)
     * @return true if it looks like a connectivity failure
     */
    public static boolean isConnectivityProblem(Throwable t) {
        while (t != null) {
            if (t instanceof java.net.ConnectException || t instanceof java.net.UnknownHostException
                    || t instanceof java.net.SocketTimeoutException) {
                return true;
            }
            if (t instanceof java.sql.SQLException sql) {
                String state = sql.getSQLState();
                if (state != null && state.startsWith("08")) return true;
            }
            String n = t.getClass().getName();
            if (n.contains("CommunicationsException") || n.contains("JDBCConnectionException")
                    || n.contains("CJCommunicationsException")) {
                return true;
            }
            t = t.getCause();
        }
        return false;
    }
}
