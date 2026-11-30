package com.pos.data.config;

import com.pos.data.dao.DataAccessException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton that owns the database configuration and hands out JDBC connections.
 * <p>
 * Credentials are never hard coded: they come from environment variables
 * ({@code POS_DB_URL}, {@code POS_DB_USER}, {@code POS_DB_PASSWORD}) or from
 * {@code config/database.properties}. Creating the singleton never connects, so the
 * application can start (and show a clear message) when MySQL is down.
 * Each call to {@link #getConnection()} returns a fresh connection that the caller
 * must close; a connection pool can be plugged in here later (NFR-20).
 */
public final class DBConnection {
    /** Default location of the configuration file, relative to the working directory. */
    public static final String CONFIG_PATH = "config/database.properties";
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/pos_db?createDatabaseIfNotExist=true&useSSL=false"
                    + "&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=3000";

    private static volatile DBConnection instance;

    private final String url;
    private final String user;
    private final String password;
    private final Properties properties;

    private DBConnection() {
        this.properties = loadProperties();
        this.url = pick("POS_DB_URL", "db.url", DEFAULT_URL);
        this.user = pick("POS_DB_USER", "db.user", null);
        this.password = pick("POS_DB_PASSWORD", "db.password", "");
    }

    /** @return the shared instance */
    public static DBConnection getInstance() {
        if (instance == null) {
            synchronized (DBConnection.class) {
                if (instance == null) {
                    instance = new DBConnection();
                }
            }
        }
        return instance;
    }

    private static Properties loadProperties() {
        Properties p = new Properties();
        Path file = Paths.get(CONFIG_PATH);
        if (Files.isReadable(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Could not read " + CONFIG_PATH + ": " + e.getMessage());
            }
        }
        return p;
    }

    private String pick(String env, String key, String fallback) {
        String v = System.getenv(env);
        if (v == null || v.isBlank()) v = System.getProperty(key);
        if (v == null || v.isBlank()) v = properties.getProperty(key);
        return (v == null || v.isBlank()) ? fallback : v;
    }

    /**
     * Opens a new connection. The caller is responsible for closing it.
     *
     * @throws DataAccessException if the configuration is incomplete or the database is unreachable
     */
    public Connection getConnection() {
        if (user == null) {
            throw new DataAccessException("Database user is not configured. Copy config/database.properties.example "
                    + "to config/database.properties and fill in db.user / db.password.");
        }
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to the database: " + e.getMessage(), e);
        }
    }

    /** @return true if a connection can be opened and answers within two seconds */
    public boolean testConnection() {
        try (Connection c = getConnection()) {
            return c.isValid(2);
        } catch (DataAccessException | SQLException e) {
            return false;
        }
    }

    /** Kept for symmetry with {@link #getConnection()}; connections are closed by their users. */
    public void closeConnection() {
        // No shared connection is held, so nothing to close.
    }

    /** @return the JDBC URL (used to configure Hibernate) */
    public String getUrl() { return url; }
    /** @return the database user */
    public String getUser() { return user; }
    /** @return the database password */
    public String getPassword() { return password; }

    /** @return a configuration property from {@code database.properties}, or the fallback */
    public String getProperty(String key, String fallback) {
        String sys = System.getProperty(key);
        return sys != null && !sys.isBlank() ? sys : properties.getProperty(key, fallback);
    }
}
