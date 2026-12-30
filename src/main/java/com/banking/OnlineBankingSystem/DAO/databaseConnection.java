package com.banking.OnlineBankingSystem.DAO;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

/**
 * Provides JDBC connections to MySQL using credentials from
 * application.properties (or DB_URL / DB_USERNAME / DB_PASSWORD env vars)
 * so no secrets are hardcoded in source control.
 */
public class databaseConnection {
    static final String JDBC_DRIVER = "com.mysql.cj.jdbc.Driver";

    private static final String DB_URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties props = new Properties();
        try (InputStream in = databaseConnection.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        DB_URL = resolveSetting(props, "spring.datasource.url", "DB_URL");
        USER = resolveSetting(props, "spring.datasource.username", "DB_USERNAME");
        PASSWORD = resolveSetting(props, "spring.datasource.password", "DB_PASSWORD");
    }

    private static String resolveSetting(Properties props, String propKey, String envKey) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal;
        }
        return props.getProperty(propKey);
    }

    public Connection createConnection() {
        try {
            if (DB_URL == null || USER == null || PASSWORD == null) {
                throw new IllegalStateException(
                        "Database credentials not configured. Copy application.properties.example to application.properties (see README.md).");
            }
            // to load and register the driver.
            Class.forName(JDBC_DRIVER);
            // ESTABLISH CONNECTION and return it.
            System.out.println("Establishing connection...");
            return DriverManager.getConnection(DB_URL, USER, PASSWORD);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }
}
