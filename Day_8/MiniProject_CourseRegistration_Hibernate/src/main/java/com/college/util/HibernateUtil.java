package com.college.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Central thread-safe manager for the Hibernate {@link SessionFactory} (replaces raw JDBC {@code DBConnection}).
 * <p>
 * Loads {@code hibernate.cfg.xml} from the classpath by default, with optional overrides via
 * environment variables ({@code DB_URL}, {@code DB_USER}, {@code DB_PASSWORD}) or system property
 * {@code -Dhibernate.config=<resource>}.
 */
public final class HibernateUtil {

    private static volatile SessionFactory sessionFactory;

    private HibernateUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null || sessionFactory.isClosed()) {
            synchronized (HibernateUtil.class) {
                if (sessionFactory == null || sessionFactory.isClosed()) {
                    String configResource = System.getProperty("hibernate.config", "hibernate.cfg.xml");
                    sessionFactory = buildSessionFactory(configResource);
                }
            }
        }
        return sessionFactory;
    }

    /**
     * Rebuilds the shared {@link SessionFactory} from a specific configuration resource (used in tests).
     */
    public static synchronized SessionFactory rebuildForConfig(String configResource) {
        shutdown();
        sessionFactory = buildSessionFactory(configResource);
        return sessionFactory;
    }

    private static SessionFactory buildSessionFactory(String configResource) {
        try {
            Configuration cfg = new Configuration().configure(configResource);

            String envUrl = firstNonBlank(System.getProperty("DB_URL"), System.getenv("DB_URL"));
            String envUser = firstNonBlank(System.getProperty("DB_USER"), System.getenv("DB_USER"));
            String envPass = firstNonBlank(System.getProperty("DB_PASSWORD"), System.getenv("DB_PASSWORD"));

            if (envUrl != null) {
                cfg.setProperty("hibernate.connection.url", envUrl);
            }
            if (envUser != null) {
                cfg.setProperty("hibernate.connection.username", envUser);
            }
            if (envPass != null) {
                cfg.setProperty("hibernate.connection.password", envPass);
            }

            return cfg.buildSessionFactory();
        } catch (Exception e) {
            throw new DataAccessException("Failed to initialize Hibernate SessionFactory from " + configResource, e);
        }
    }

    public static synchronized void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        if (b != null && !b.isBlank()) {
            return b.trim();
        }
        return null;
    }
}
