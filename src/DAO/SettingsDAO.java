package DAO;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DAO for Settings table - handles system configuration
 * Fixed: Removed reference to 'updated_at' column to match current schema.
 */
public class SettingsDAO {

    /**
     * Get a setting value by key
     */
    public String getSetting(String key) {
        String sql = "SELECT setting_value FROM settings WHERE setting_key = ?";

        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, key);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getString("setting_value");
            }

        } catch (SQLException e) {
            System.err.println("Error fetching setting: " + e.getMessage());
        }

        return null;
    }

    /**
     * Set a setting value (creates if doesn't exist, updates if exists)
     */
    public boolean setSetting(String key, String value) {
        if (settingExists(key)) {
            return updateSetting(key, value);
        } else {
            return createSetting(key, value);
        }
    }

    /**
     * Check if setting exists
     */
    public boolean settingExists(String key) {
        String sql = "SELECT COUNT(*) FROM settings WHERE setting_key = ?";

        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, key);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.err.println("Error checking setting existence: " + e.getMessage());
        }

        return false;
    }

    /**
     * Create new setting
     */
    private boolean createSetting(String key, String value) {
        String sql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, key);
            stmt.setString(2, value);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.err.println("Error creating setting: " + e.getMessage());
        }

        return false;
    }

    /**
     * Update existing setting
     * FIX: Removed 'updated_at = CURRENT_TIMESTAMP' to prevent SQL error
     */
    private boolean updateSetting(String key, String value) {
        String sql = "UPDATE settings SET setting_value = ? WHERE setting_key = ?";

        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, value);
            stmt.setString(2, key);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.err.println("Error updating setting: " + e.getMessage());
        }

        return false;
    }

    /**
     * Delete a setting
     */
    public boolean deleteSetting(String key) {
        String sql = "DELETE FROM settings WHERE setting_key = ?";

        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, key);
            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting setting: " + e.getMessage());
        }

        return false;
    }

    /**
     * Get all settings
     */
    public Map<String, String> getAllSettings() {
        Map<String, String> settings = new HashMap<>();
        String sql = "SELECT setting_key, setting_value FROM settings";

        try (Connection conn = DatabaseConnection.getErpConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                settings.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching all settings: " + e.getMessage());
        }

        return settings;
    }
}