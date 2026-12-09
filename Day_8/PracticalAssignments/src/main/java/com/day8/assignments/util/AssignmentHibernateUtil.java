package com.day8.assignments.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class AssignmentHibernateUtil {

    private static volatile SessionFactory sessionFactory;

    private AssignmentHibernateUtil() {
    }

    public static SessionFactory getSessionFactory() {
        if (sessionFactory == null || sessionFactory.isClosed()) {
            synchronized (AssignmentHibernateUtil.class) {
                if (sessionFactory == null || sessionFactory.isClosed()) {
                    sessionFactory = new Configuration().configure("hibernate.cfg.xml").buildSessionFactory();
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
