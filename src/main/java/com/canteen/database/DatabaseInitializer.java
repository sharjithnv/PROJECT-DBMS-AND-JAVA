package com.canteen.database;

import java.io.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Initializes database tables, views, triggers, and seed data from schema.sql.
 */
public final class DatabaseInitializer {

    private static final Logger LOGGER = Logger.getLogger(DatabaseInitializer.class.getName());

    private DatabaseInitializer() {
    }

    /**
     * Checks if required tables exist. If missing, runs schema.sql.
     */
    public static boolean initializeIfRequired() {
        try {
            // First ensure canteen_db database exists
            ensureDatabaseExists();

            if (!tablesExist()) {
                LOGGER.info("Tables not found. Running schema.sql initialization...");
                boolean ok = executeSchemaScript();
                ensureMigrationsApplied();
                return ok;
            } else {
                LOGGER.info("Database schema already initialized.");
                ensureMigrationsApplied();
                return true;
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to initialize database", e);
            return false;
        }
    }

    public static void ensureDatabaseExists() throws Exception {
        try (Connection conn = DBConnection.getServerConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DBConnection.getDbName() +
                    " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;");
        }
    }

    public static boolean tablesExist() {
        String query = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ? AND table_name IN ('orders', 'students', 'food_items')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, DBConnection.getDbName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) >= 3;
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Check tables exist failed: " + e.getMessage());
        }
        return false;
    }

    /**
     * Checks and applies any incremental migrations to ensure schema consistency.
     */
    public static void ensureMigrationsApplied() {
        String colCheckQuery = "SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = ? AND table_name = 'payments' AND column_name = 'payment_ref'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(colCheckQuery)) {
            ps.setString(1, DBConnection.getDbName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    LOGGER.info("Applying migration: Adding payment_ref, expires_at, signature to payments table...");
                    try (Statement stmt = conn.createStatement()) {
                        stmt.executeUpdate("ALTER TABLE payments " +
                                "ADD COLUMN payment_ref VARCHAR(64) NULL AFTER payment_status, " +
                                "ADD COLUMN expires_at TIMESTAMP NULL AFTER payment_ref, " +
                                "ADD COLUMN signature VARCHAR(128) NULL AFTER expires_at, " +
                                "MODIFY COLUMN transaction_ref VARCHAR(100) NULL, " +
                                "MODIFY COLUMN payment_date TIMESTAMP NULL");
                        stmt.executeUpdate("UPDATE payments SET payment_ref = CONCAT('PREF-MIGRATE-', payment_id), " +
                                "expires_at = DATE_ADD(payment_date, INTERVAL 5 MINUTE), " +
                                "signature = 'MIGRATED' WHERE payment_ref IS NULL");
                        stmt.executeUpdate("ALTER TABLE payments MODIFY COLUMN payment_ref VARCHAR(64) NOT NULL, " +
                                "ADD CONSTRAINT uq_payments_pref UNIQUE (payment_ref)");
                    }
                    LOGGER.info("Migration applied successfully.");
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Migration check or execution failed: " + e.getMessage());
        }

        // Check food_items image_url column
        String foodColCheck = "SELECT COUNT(*) FROM information_schema.columns " +
                "WHERE table_schema = ? AND table_name = 'food_items' AND column_name = 'image_url'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(foodColCheck)) {
            ps.setString(1, DBConnection.getDbName());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    LOGGER.info("Applying migration: Adding image_url to food_items table...");
                    try (Statement stmt = conn.createStatement()) {
                        stmt.executeUpdate("ALTER TABLE food_items ADD COLUMN image_url VARCHAR(255) NULL");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'masala_dosa.jpg' WHERE name LIKE '%Dosa%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'idli_vada.jpg' WHERE name LIKE '%Idli%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'kanda_poha.jpg' WHERE name LIKE '%Poha%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'puri_bhaji.jpg' WHERE name LIKE '%Puri%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'south_indian_thali.jpg' WHERE name LIKE '%Thali%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'rajma_chawal.jpg' WHERE name LIKE '%Rajma%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'veg_noodles.jpg' WHERE name LIKE '%Noodles%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'paneer_butter_masala.jpg' WHERE name LIKE '%Paneer Butter%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'crispy_samosa.jpg' WHERE name LIKE '%Samosa%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'veg_sandwich.jpg' WHERE name LIKE '%Sandwich%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'paneer_roll.jpg' WHERE name LIKE '%Kathi Roll%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'french_fries.jpg' WHERE name LIKE '%Fries%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'masala_chai.jpg' WHERE name LIKE '%Chai%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'filter_coffee.jpg' WHERE name LIKE '%Coffee%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'lime_soda.jpg' WHERE name LIKE '%Lime%'");
                        stmt.executeUpdate("UPDATE food_items SET image_url = 'mango_lassi.jpg' WHERE name LIKE '%Lassi%'");
                    }
                    LOGGER.info("Food items image_url migration applied successfully.");
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Food items migration check failed: " + e.getMessage());
        }
    }

    /**
     * Parses and executes schema.sql respecting DELIMITER blocks.
     */
    public static boolean executeSchemaScript() {
        String script = readSchemaSql();
        if (script == null || script.trim().isEmpty()) {
            LOGGER.severe("schema.sql content could not be read.");
            return false;
        }

        try (Connection conn = DBConnection.getConnection()) {
            List<String> commands = parseSqlCommands(script);
            try (Statement stmt = conn.createStatement()) {
                for (String cmd : commands) {
                    String trimmed = cmd.trim();
                    if (!trimmed.isEmpty()) {
                        stmt.execute(trimmed);
                    }
                }
            }
            LOGGER.info("Database schema script executed successfully (" + commands.size() + " commands).");
            return true;
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed executing schema script", e);
            return false;
        }
    }

    private static String readSchemaSql() {
        // Try file system first
        File file = new File("schema.sql");
        if (file.exists() && file.canRead()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                return sb.toString();
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Error reading schema.sql from file system", e);
            }
        }

        // Fall back to classpath
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/schema.sql")) {
            if (in != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append("\n");
                    }
                    return sb.toString();
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error reading /schema.sql from classpath", e);
        }

        return null;
    }

    /**
     * Splits SQL script into executable statements, properly parsing DELIMITER directives.
     */
    private static List<String> parseSqlCommands(String script) {
        List<String> commands = new ArrayList<>();
        String delimiter = ";";

        String[] lines = script.split("\\r?\\n");
        StringBuilder currentCmd = new StringBuilder();

        for (String rawLine : lines) {
            String line = rawLine.trim();

            if (line.startsWith("--") || line.startsWith("#")) {
                continue; // Skip comments
            }

            if (line.toUpperCase().startsWith("DELIMITER")) {
                String newDelim = line.substring(9).trim();
                if (!newDelim.isEmpty()) {
                    delimiter = newDelim;
                }
                continue;
            }

            currentCmd.append(rawLine).append("\n");

            if (line.endsWith(delimiter)) {
                String full = currentCmd.toString().trim();
                if (full.endsWith(delimiter)) {
                    full = full.substring(0, full.length() - delimiter.length()).trim();
                }
                if (!full.isEmpty()) {
                    commands.add(full);
                }
                currentCmd.setLength(0);
            }
        }

        if (currentCmd.length() > 0 && !currentCmd.toString().trim().isEmpty()) {
            commands.add(currentCmd.toString().trim());
        }

        return commands;
    }
}

