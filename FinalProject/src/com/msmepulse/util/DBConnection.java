package com.msmepulse.util;

import com.msmepulse.exception.AppException;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DBConnection {
    private static final Logger LOGGER = Logger.getLogger(DBConnection.class.getName());
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/msmepulse?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata";

    private static volatile String dbUrl;
    private static volatile String dbUser;
    private static volatile String dbPassword;
    private static volatile boolean initialized = false;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "MySQL JDBC Driver not found on classpath", e);
        }
    }

    private DBConnection() {
    }

    private static synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        Properties props = new Properties();
        boolean loaded = false;

        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
                loaded = true;
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Unable to read db.properties from classpath", e);
        }

        if (!loaded) {
            Path localConfig = Path.of("config", "db.properties");
            if (Files.isRegularFile(localConfig)) {
                try (InputStream in = new FileInputStream(localConfig.toFile())) {
                    props.load(in);
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Unable to read config/db.properties", e);
                }
            }
        }

        String envUrl = System.getenv("MSME_DB_URL");
        String envUser = System.getenv("MSME_DB_USER");
        String envPassword = System.getenv("MSME_DB_PASSWORD");

        dbUrl = notBlank(envUrl) ? envUrl.trim() : props.getProperty("db.url", DEFAULT_URL).trim();
        dbUser = notBlank(envUser) ? envUser.trim() : props.getProperty("db.user", "root").trim();
        dbPassword = envPassword != null ? envPassword : props.getProperty("db.password", "");
        initialized = true;
    }

    public static Connection getConnection() {
        ensureInitialized();
        try {
            return DriverManager.getConnection(dbUrl, dbUser, dbPassword);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to establish database connection", e);
            throw new AppException("Service temporarily unavailable. Please try again later.", e);
        }
    }

    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.rollback();
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Rollback failed", e);
            }
        }
    }

    public static void restoreAutoCommitAndClose(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.getAutoCommit()) {
                    conn.setAutoCommit(true);
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Failed to restore autoCommit", e);
            }
            try {
                conn.close();
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Failed to close connection", e);
            }
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
