package Service;

import DAO.AdminDAO;
import Users.Admin;
import Factory.UserFactory;
import java.util.List;

public class DatabaseSeeder {

    public static void run() {
        System.out.println("--- Checking Database Seed Data ---");
        seedAdmin();
        System.out.println("-----------------------------------");
    }

    private static void seedAdmin() {
        AdminDAO adminDAO = new AdminDAO();

        try {
            // Check if any admins exist
            List<Admin> admins = adminDAO.getAllAdmins();

            if (admins == null || admins.isEmpty()) {
                System.out.println("No admins found. Creating default admin...");

                try {
                    // UserFactory.createNewAdmin automatically hashes the password
                    // Credentials: username="admin1", password="password"
                    Admin defaultAdmin = UserFactory.createNewAdmin("admin1", "password");

                    // We use AdminDAO directly to bypass AuthService permissions
                    // (since no one is logged in yet)
                    int uid = adminDAO.addAdmin(defaultAdmin);

                    if (uid != -1) {
                        System.out.println("SUCCESS: Default Admin created.");
                        System.out.println(" -> Username: admin1");
                        System.out.println(" -> Password: password");
                    } else {
                        System.err.println("FAILED: Could not create default admin.");
                    }
                } catch (Exception e) {
                    System.err.println("Error creating admin object: " + e.getMessage());
                }
            } else {
                System.out.println("Admin accounts exist. Skipping seed.");
            }
        } catch (Exception e) {
            System.err.println("Database connection error during seeding: " + e.getMessage());
            System.err.println("Ensure MySQL is running and 'auth_db' exists.");
        }
    }
}