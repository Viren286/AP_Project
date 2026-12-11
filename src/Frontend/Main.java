package Frontend;

import javax.swing.*;
import Service.DatabaseSeeder;

public class Main {
    public static void main(String[] args) {
        // 1. Setup Look and Feel
        ThemeSetup.setup();

        // 2. Seed the database (Create default admin if DB is empty)
        DatabaseSeeder.run();

        // 3. Launch the Frontend Controller
        SwingUtilities.invokeLater(() -> new AppController());
    }
}