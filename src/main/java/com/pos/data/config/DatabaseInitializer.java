package com.pos.data.config;

import com.pos.data.dao.DataAccessException;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Creates the schema (and optionally demo data) from the versioned SQL scripts in
 * {@code /db} the first time the application runs against an empty database.
 */
public final class DatabaseInitializer {
    private DatabaseInitializer() { }

    /**
     * Ensures the schema exists.
     *
     * @return true if the schema had to be created
     * @throws DataAccessException if the database cannot be reached or a script fails
     */
    public static boolean ensureSchema() {
        try (Connection c = DBConnection.getInstance().getConnection()) {
            if (DatabaseUtils.tableExists(c, DatabaseUtils.TABLE_USER)) {
                return false;
            }
            run(c, "/db/V1__schema.sql");
            boolean demo = Boolean.parseBoolean(DBConnection.getInstance().getProperty("db.seed.demo", "true"));
            if (demo) {
                run(c, "/db/V2__demo_data.sql");
            }
            return true;
        } catch (SQLException e) {
            throw new DataAccessException("Database initialisation failed: " + e.getMessage(), e);
        }
    }

    private static void run(Connection c, String resource) throws SQLException {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream(resource)) {
            if (in == null) throw new DataAccessException("Missing script " + resource);
            DatabaseUtils.runScript(c, in);
        } catch (IOException e) {
            throw new DataAccessException("Cannot read " + resource, e);
        }
    }
}
