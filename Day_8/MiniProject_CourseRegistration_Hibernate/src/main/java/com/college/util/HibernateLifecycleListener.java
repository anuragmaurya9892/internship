package com.college.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

/**
 * Ensures the Hibernate {@link org.hibernate.SessionFactory} is cleanly shut down
 * when the Tomcat web application stops or undeploys.
 */
public class HibernateLifecycleListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        sce.getServletContext().log("Course Registration Hibernate/JPA module initialized.");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        HibernateUtil.shutdown();
        sce.getServletContext().log("Hibernate SessionFactory shut down cleanly.");
    }
}
