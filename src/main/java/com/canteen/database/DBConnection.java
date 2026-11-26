package com.canteen.database;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages JDBC connections to MySQL database using config.properties.
 * Uses ONLY plain JDBC (Connection, PreparedStatement).
 */
public final class DBConnection {

    private static final Logger LOGGER = Logger.getLogger(DBConnection.class.getName());
    private static final String CONFIG_FILE_NAME = "config.properties";

    private static String host = "localhost";
    private static int port = 3306;
    private static String dbName = "canteen_db";
    private static String user = "root";
    private static String password = "root";
    private static int timeoutSec = 5;
    private static Properties loadedProperties = new Properties();

    private static String lastError = null;

    static {
        loadConfiguration();
    }

    private DBConnection() {
        // Prevent instantiation
    }

    /**
     * Loads database credentials from external config.properties or classpath resource.
     */
    public static synchronized void loadConfiguration() {
        Properties props = new Properties();
        boolean loaded = false;

        // 1. Check current working directory
        File externalFile = new File(CONFIG_FILE_NAME);
        if (externalFile.exists() && externalFile.canRead()) {
            try (InputStream in = new FileInputStream(externalFile)) {
                props.load(in);
                loaded = true;
                LOGGER.info("Loaded configuration from external file: " + externalFile.getAbsolutePath());
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Failed reading external config file", e);
            }
        }

        // 2. Fall back to classpath resource
        if (!loaded) {
            try (InputStream in = DBConnection.class.getResourceAsStream("/" + CONFIG_FILE_NAME)) {
                if (in != null) {
                    props.load(in);
                    loaded = true;
                    LOGGER.info("Loaded configuration from classpath resource: /" + CONFIG_FILE_NAME);
                }
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Failed reading classpath config file", e);
            }
        }

        if (loaded) {
            loadedProperties = props;
            host = props.getProperty("db.host", host).trim();
            try {
                port = Integer.parseInt(props.getProperty("db.port", String.valueOf(port)).trim());
            } catch (NumberFormatException ignored) {
            }
            dbName = props.getProperty("db.name", dbName).trim();
            user = props.getProperty("db.user", user).trim();
            password = props.getProperty("db.password", password).trim();
            try {
                timeoutSec = Integer.parseInt(props.getProperty("db.timeout", String.valueOf(timeoutSec)).trim());
            } catch (NumberFormatException ignored) {
            }
        }

        // Register MySQL Driver
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            lastError = "MySQL Connector/J Driver class not found: " + e.getMessage();
            LOGGER.log(Level.SEVERE, lastError, e);
        }
    }

    public static synchronized void setCredentials(String newHost, int newPort, String newDbName, String newUser, String newPassword) {
        host = newHost;
        port = newPort;
        dbName = newDbName;
        user = newUser;
        password = newPassword;
    }

    public static String getJdbcUrl() {
        return String.format("jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=%d",
                host, port, dbName, timeoutSec * 1000);
    }

    public static String getServerJdbcUrl() {
        return String.format("jdbc:mysql://%s:%d/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&connectTimeout=%d",
                host, port, timeoutSec * 1000);
    }

    /**
     * Obtains a new database Connection to canteen_db.
     */
    public static Connection getConnection() throws SQLException {
        try {
            DriverManager.setLoginTimeout(timeoutSec);
            Connection conn = DriverManager.getConnection(getJdbcUrl(), user, password);
            lastError = null;
            return conn;
        } catch (SQLException e) {
            lastError = e.getMessage();
            throw e;
        }
    }

    /**
     * Obtains a connection to the MySQL server (without specifying database).
     * Useful for initial database creation.
     */
    public static Connection getServerConnection() throws SQLException {
        try {
            DriverManager.setLoginTimeout(timeoutSec);
            return DriverManager.getConnection(getServerJdbcUrl(), user, password);
        } catch (SQLException e) {
            lastError = e.getMessage();
            throw e;
        }
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    public static String getLastError() {
        return lastError;
    }

    public static String getHost() {
        return host;
    }

    public static int getPort() {
        return port;
    }

    public static String getDbName() {
        return dbName;
    }

    public static String getUser() {
        return user;
    }

    public static String getPassword() {
        return password;
    }

    public static synchronized String getProperty(String key, String defaultValue) {
        return loadedProperties.getProperty(key, defaultValue);
    }
}

