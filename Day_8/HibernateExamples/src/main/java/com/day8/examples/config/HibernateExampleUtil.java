package com.day8.examples.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Section 2: Utility class managing the heavyweight, thread-safe {@link SessionFactory}.
 * <p>
 * Defaults to {@code hibernate-h2.cfg.xml} (H2 in-memory MySQL mode) so all examples run out-of-the-box.
 * Pass {@code -Ddb.mode=mysql} to load {@code hibernate.cfg.xml} targeting local MySQL 8.
 */
public final class HibernateExampleUtil {

    private static volatile SessionFactory sessionFactory;

    private HibernateExampleUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null || sessionFactory.isClosed()) {
            synchronized (HibernateExampleUtil.class) {
                if (sessionFactory == null || sessionFactory.isClosed()) {
                    String mode = System.getProperty("db.mode", "h2").trim().toLowerCase();
                    String configFile = "mysql".equals(mode) ? "hibernate.cfg.xml" : "hibernate-h2.cfg.xml";
                    System.out.println("[HibernateExampleUtil] Initializing SessionFactory using: " + configFile);
                    Configuration cfg = new Configuration().configure(configFile);
                    sessionFactory = cfg.buildSessionFactory();
                }
            }
        }
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
