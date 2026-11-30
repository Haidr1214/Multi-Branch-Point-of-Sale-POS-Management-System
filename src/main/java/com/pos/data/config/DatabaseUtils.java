package com.pos.data.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Table name constants and small JDBC helpers shared by the data layer. */
public final class DatabaseUtils {
    public static final String TABLE_BRANCH = "branch";
    public static final String TABLE_USER = "app_user";
    public static final String TABLE_CATEGORY = "category";
    public static final String TABLE_PRODUCT = "product";
    public static final String TABLE_INVENTORY = "branch_inventory";
    public static final String TABLE_VENDOR = "vendor";
    public static final String TABLE_SALE = "sale";
    public static final String TABLE_SALE_ITEM = "sale_item";
    public static final String TABLE_STOCK_MOVEMENT = "stock_movement";

    private DatabaseUtils() { }

    /** Closes resources quietly. */
    public static void closeQuietly(AutoCloseable... resources) {
        for (AutoCloseable r : resources) {
            if (r != null) {
                try { r.close(); } catch (Exception ignored) { /* nothing to do */ }
            }
        }
    }

    /** @return true if the table exists in the connected schema */
    public static boolean tableExists(Connection c, String table) throws SQLException {
        DatabaseMetaData md = c.getMetaData();
        try (ResultSet rs = md.getTables(c.getCatalog(), null, table, new String[] {"TABLE"})) {
            return rs.next();
        }
    }

    /**
     * Executes a SQL script (statements separated by semicolons, {@code --} comment lines ignored).
     *
     * @return number of statements executed
     */
    public static int runScript(Connection c, InputStream script) throws IOException, SQLException {
        StringBuilder current = new StringBuilder();
        int count = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(script, StandardCharsets.UTF_8));
             Statement st = c.createStatement()) {
            String line;
            while ((line = r.readLine()) != null) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("--")) continue;
                current.append(line).append('\n');
                if (t.endsWith(";")) {
                    st.execute(current.toString());
                    current.setLength(0);
                    count++;
                }
            }
        }
        return count;
    }
}
