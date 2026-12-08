package com.msmepulse.util;

import com.msmepulse.service.ImapReplySyncService;
import com.msmepulse.service.SmtpMailService;
import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages background IMAP reply polling and cleans up webapp-loaded JDBC drivers
 * and background threads on context shutdown to prevent Tomcat classloader leaks.
 */
public class AppLifecycleListener implements ServletContextListener {
    private static final Logger LOGGER = Logger.getLogger(AppLifecycleListener.class.getName());
    private ScheduledExecutorService imapScheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        SmtpMailService smtpMailService = new SmtpMailService();
        SmtpMailService.SmtpConfig config = smtpMailService.loadConfig();
        if (config.isImapReady()) {
            int pollSeconds = Math.max(15, config.getImapPollSeconds());
            ImapReplySyncService syncService = new ImapReplySyncService();
            imapScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "msme-imap-reply-sync");
                t.setDaemon(true);
                return t;
            });
            imapScheduler.scheduleWithFixedDelay(() -> {
                try {
                    syncService.syncReplies(true);
                } catch (Throwable t) {
                    LOGGER.log(Level.WARNING, "Background IMAP reply sync error", t);
                }
            }, 10, pollSeconds, TimeUnit.SECONDS);
            LOGGER.info("Started background IMAP reply sync every " + pollSeconds + "s ("
                    + config.getImapHost() + ":" + config.getImapPort() + ").");
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (imapScheduler != null) {
            imapScheduler.shutdownNow();
            try {
                imapScheduler.awaitTermination(3, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            imapScheduler = null;
        }

        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() == cl) {
                try {
                    DriverManager.deregisterDriver(driver);
                } catch (SQLException ignored) {
                    // Best-effort cleanup during webapp shutdown
                }
            }
        }
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
