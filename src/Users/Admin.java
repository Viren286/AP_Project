package Users;

/**
 * Admin class - has full system access
 */
public class Admin extends User {

    /**
     * Constructor for new Admin
     * WHEN USED: Creating a new admin account
     *
     * @param username Username
     * @param password Plain text password (will be hashed by User constructor)
     */
    public Admin(String username, String password) throws IllegalArgumentException {
        super(username, password);
    }

    /**
     * Constructor for existing Admin (from database)
     * WHEN USED: Loading admin from database via AdminDAO
     *
     * @param id Admin's user ID
     * @param username Username
     * @param passwordHash BCrypt hashed password
     * @param status Account status (0=active, 1=inactive)
     */
    public Admin(int id, String username, String passwordHash, int status) {
        super(id, username, passwordHash, status);
    }
}