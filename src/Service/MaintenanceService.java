package Service;

import Constants.UserRole;
import DAO.SettingsDAO;
import Users.User;

/**
 * MaintenanceService - Handles maintenance mode operations
 * WHEN USED: Admin toggling maintenance mode, checking if operations are allowed
 */
public class MaintenanceService {
    private SettingsDAO settingsDAO;
    private AuthService authService;

    public MaintenanceService(AuthService authService) {
        this.settingsDAO = new SettingsDAO();
        this.authService = authService;
    }

    /**
     * Toggle maintenance mode ON/OFF
     * WHEN USED: Admin dashboard - Maintenance Mode toggle button
     *
     * @param enabled true to enable maintenance mode, false to disable
     * @return ServiceResult with success status
     */
    public ServiceResult setMaintenanceMode(boolean enabled) {
        try {
            // Check authorization - only admins can toggle maintenance mode
            if (authService == null || !authService.isAdmin()) {
                return new ServiceResult(false, "Unauthorized: Admin access required");
            }

            // Update maintenance mode setting
            boolean success = settingsDAO.setSetting("maintenance_mode", enabled ? "true" : "false");

            if (!success) {
                return new ServiceResult(false, "Failed to update maintenance mode");
            }

            String message = enabled ?
                    "Maintenance mode enabled - Students and instructors can view but not modify data" :
                    "Maintenance mode disabled - Normal operations resumed";

            System.out.println(message);
            return new ServiceResult(true, message);

        } catch (Exception e) {
            System.err.println("Toggle maintenance mode error: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "System error while toggling maintenance mode");
        }
    }

    /**
     * Check if maintenance mode is currently active
     * WHEN USED: Before allowing any write operations, displaying maintenance banner
     *
     * @return true if maintenance mode is ON
     */
    public boolean isMaintenanceModeActive() {
        try {
            String value = settingsDAO.getSetting("maintenance_mode");
            return value != null && value.equalsIgnoreCase("true");
        } catch (Exception e) {
            System.err.println("Error checking maintenance mode: " + e.getMessage());
            // Default to false (allow operations) if error occurs
            return false;
        }
    }

    /**
     * Check if user can perform write operations
     * WHEN USED: Before any create/update/delete operation
     *
     * @param user User attempting operation
     * @return true if user can perform writes
     */
    public boolean canPerformWrites(User user) {
        // Admin can always perform writes
        if (authService != null && authService.isAdmin()) {
            return true;
        }

        // If maintenance mode is ON, non-admins cannot write
        if (isMaintenanceModeActive()) {
            return false;
        }

        // Otherwise, writes are allowed
        return true;
    }

    /**
     * Check if user can perform write operations with detailed result
     * WHEN USED: When you need to show specific error message to user
     *
     * @param user User attempting operation
     * @param operation Description of operation (e.g., "enrollment", "grade entry")
     * @return ValidationResult with success status and message
     */
    public ValidationResult validateWriteOperation(User user, String operation) {
        // Check if user is logged in
        if (user == null) {
            return new ValidationResult(false, "User not logged in");
        }

        // Admin can always perform writes
        if (authService != null && authService.isAdmin()) {
            return new ValidationResult(true, "Operation allowed");
        }

        // Check maintenance mode
        if (isMaintenanceModeActive()) {
            return new ValidationResult(false,
                    "System is in maintenance mode. " + operation + " is currently disabled. Please try again later.");
        }

        // Check user status
        if (user.getStatus() != 0) {
            return new ValidationResult(false,
                    "Your account is suspended. Please contact administrator.");
        }

        return new ValidationResult(true, "Operation allowed");
    }

    /**
     * Get current maintenance mode status with details
     * WHEN USED: Admin dashboard displaying current system status
     *
     * @return MaintenanceStatus object with details
     */
    public MaintenanceStatus getMaintenanceStatus() {
        try {
            boolean isActive = isMaintenanceModeActive();
            String lastToggled = settingsDAO.getSetting("maintenance_mode_last_toggled");
            String toggledBy = settingsDAO.getSetting("maintenance_mode_toggled_by");

            return new MaintenanceStatus(isActive, lastToggled, toggledBy);

        } catch (Exception e) {
            System.err.println("Error getting maintenance status: " + e.getMessage());
            return new MaintenanceStatus(false, null, null);
        }
    }

    /**
     * Set maintenance mode with tracking info
     * WHEN USED: Admin toggle with tracking who and when
     *
     * @param enabled true to enable, false to disable
     * @param adminUsername Username of admin toggling the mode
     * @return ServiceResult with success status
     */
    public ServiceResult setMaintenanceModeWithTracking(boolean enabled, String adminUsername) {
        try {
            // Check authorization
            if (authService == null || !authService.isAdmin()) {
                return new ServiceResult(false, "Unauthorized: Admin access required");
            }

            // Update maintenance mode
            boolean success = settingsDAO.setSetting("maintenance_mode", enabled ? "true" : "false");

            if (!success) {
                return new ServiceResult(false, "Failed to update maintenance mode");
            }

            // Track who and when
            settingsDAO.setSetting("maintenance_mode_last_toggled",
                    java.time.LocalDateTime.now().toString());
            settingsDAO.setSetting("maintenance_mode_toggled_by", adminUsername);

            String message = enabled ?
                    "Maintenance mode enabled by " + adminUsername :
                    "Maintenance mode disabled by " + adminUsername;

            System.out.println(message);
            return new ServiceResult(true, message);

        } catch (Exception e) {
            System.err.println("Toggle maintenance mode error: " + e.getMessage());
            e.printStackTrace();
            return new ServiceResult(false, "System error while toggling maintenance mode");
        }
    }

    // Inner classes for return types
    public static class ServiceResult {
        private boolean success;
        private String message;

        public ServiceResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class ValidationResult {
        private boolean allowed;
        private String message;

        public ValidationResult(boolean allowed, String message) {
            this.allowed = allowed;
            this.message = message;
        }

        public boolean isAllowed() { return allowed; }
        public String getMessage() { return message; }
    }

    public static class MaintenanceStatus {
        private boolean isActive;
        private String lastToggled;
        private String toggledBy;

        public MaintenanceStatus(boolean isActive, String lastToggled, String toggledBy) {
            this.isActive = isActive;
            this.lastToggled = lastToggled;
            this.toggledBy = toggledBy;
        }

        public boolean isActive() { return isActive; }
        public String getLastToggled() { return lastToggled; }
        public String getToggledBy() { return toggledBy; }
    }
}