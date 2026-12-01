package com.pos.data.config;

import com.pos.model.Branch;
import com.pos.model.Category;
import com.pos.model.Product;
import com.pos.model.Vendor;
import java.util.HashMap;
import java.util.Map;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;

/**
 * Singleton holder of the Hibernate {@link SessionFactory}. The factory is built lazily
 * from the same credentials as {@link DBConnection}; a failed build is not cached so a
 * later call can succeed once the database is back.
 */
public final class HibernateUtil {
    private static SessionFactory sessionFactory;

    private HibernateUtil() { }

    /** @return the shared session factory (built on first use) */
    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null || sessionFactory.isClosed()) {
            sessionFactory = build();
        }
        return sessionFactory;
    }

    /** @return a new session; the caller closes it */
    public static Session openSession() {
        return getSessionFactory().openSession();
    }

    /** Closes the session factory (application shutdown). */
    public static synchronized void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
        sessionFactory = null;
    }

    private static SessionFactory build() {
        DBConnection db = DBConnection.getInstance();
        Map<String, Object> s = new HashMap<>();
        s.put("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
        s.put("hibernate.connection.url", db.getUrl());
        s.put("hibernate.connection.username", db.getUser());
        s.put("hibernate.connection.password", db.getPassword());
        s.put("jakarta.persistence.jdbc.url", db.getUrl());
        s.put("jakarta.persistence.jdbc.user", db.getUser());
        s.put("jakarta.persistence.jdbc.password", db.getPassword());
        s.put("hibernate.connection.pool_size", "5");
        s.put("hibernate.hbm2ddl.auto", "none");
        s.put("hibernate.show_sql", "false");
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder().applySettings(s).build();
        try {
            Metadata metadata = new MetadataSources(registry)
                    .addAnnotatedClass(Branch.class)
                    .addAnnotatedClass(Category.class)
                    .addAnnotatedClass(Product.class)
                    .addAnnotatedClass(Vendor.class)
                    .buildMetadata();
            return metadata.buildSessionFactory();
        } catch (RuntimeException e) {
            StandardServiceRegistryBuilder.destroy(registry);
            throw e;
        }
    }
}
