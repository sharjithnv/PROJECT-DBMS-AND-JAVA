package com.canteen;

import com.canteen.database.DatabaseInitializer;
import com.canteen.ui.LoginFrame;
import com.canteen.ui.theme.UITheme;

import javax.swing.*;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Application Entry Point for the Canteen Pre-Order System.
 * Initializes look-and-feel, verifies database schema, and launches LoginFrame.
 */
public class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        // 1. Apply customized look and feel
        UITheme.applySystemLookAndFeel();

        // 2. Initialize database in background thread
        new Thread(() -> {
            try {
                boolean ready = DatabaseInitializer.initializeIfRequired();
                if (ready) {
                    LOGGER.info("Canteen database is verified and ready.");
                } else {
                    LOGGER.warning("Database initialization could not complete. Check credentials in config.properties.");
                }
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Database init exception: " + e.getMessage());
            }
        }, "DB-Init-Thread").start();

        // 3. Launch UI on Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        });
    }
}

