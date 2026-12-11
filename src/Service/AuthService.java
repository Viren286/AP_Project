package Service;

import Constants.UserRole;
import DAO.*;
import Factory.UserFactory;
import Users.Admin;
import Users.Instructor;
import Users.Student;
import Users.User;
import org.mindrot.jbcrypt.BCrypt;
import java.util.List;
import java.sql.*;

public class AuthService {
    private UserDAO userDAO;
    private PasswordRequestDAO pwdRequestDAO;

    private User currentUser;
    private UserRole currentUserRole;

    public AuthService() {
        this.userDAO = new UserDAO();
        this.pwdRequestDAO = new PasswordRequestDAO();
    }

    public LoginResult login(String username, String password) {
        try {
            if (username == null || username.trim().isEmpty()) return new LoginResult(false, "Username empty", null, null);

            User user = userDAO.getUserByUsername(username.trim());

            if (user == null) {
                return new LoginResult(false, "Invalid username or password", null, null);
            }

            // Check Lockout Status
            if (user.getStatus() == 2) {
                return new LoginResult(false, "Account Locked due to too many failed attempts. Contact Admin.", null, null);
            }

            // Check Suspension
            if (user.getStatus() == 1) {
                return new LoginResult(false, "Account Suspended.", null, null);
            }

            // Check Password
            if (user.checkPassword(password)) {
                // Success: Reset attempts
                userDAO.resetFailedAttempts(user.getUid());

                User completeUser = userDAO.getCompleteUserById(user.getUid());
                UserRole role = userDAO.getUserType(user.getUid());

                this.currentUser = completeUser;
                this.currentUserRole = role;

                return new LoginResult(true, "Welcome", completeUser, role);
            } else {
                // Failure: Increment attempts
                userDAO.incrementFailedAttempts(user.getUid());
                checkAndLock(user.getUid());

                return new LoginResult(false, "Invalid password.", null, null);
            }

        } catch (Exception e) {
            e.printStackTrace();
            return new LoginResult(false, "System error", null, null);
        }
    }

    private void checkAndLock(int uid) {
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT failed_attempts FROM users WHERE uid=?")) {
            stmt.setInt(1, uid);
            ResultSet rs = stmt.executeQuery();
            if(rs.next() && rs.getInt(1) >= 5) {
                userDAO.lockAccount(uid);
            }
        } catch(Exception e) {}
    }

    // --- PASSWORD CHANGE REQUESTS ---

    public ServiceResult requestPasswordChange(String newPassword) {
        if(currentUser == null) return new ServiceResult(false, "Not logged in");
        if(newPassword.length() < 6) return new ServiceResult(false, "Password too short (min 6 chars)");

        String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        if(pwdRequestDAO.createRequest(currentUser.getUid(), hash)) {
            return new ServiceResult(true, "Request sent to Admin. Please wait for approval.");
        }
        return new ServiceResult(false, "Failed to send request.");
    }

    public List<PasswordRequestDAO.RequestData> getPendingRequests() {
        if(!isAdmin()) return null;
        return pwdRequestDAO.getAllRequests();
    }

    public ServiceResult handlePasswordRequest(int reqId, int userId, String newHash, boolean approve) {
        if(!isAdmin()) return new ServiceResult(false, "Unauthorized");

        if(approve) {
            if(userDAO.updatePasswordHash(userId, newHash)) {
                pwdRequestDAO.deleteRequest(reqId);
                return new ServiceResult(true, "Password Updated Successfully.");
            }
            return new ServiceResult(false, "Update failed.");
        } else {
            pwdRequestDAO.deleteRequest(reqId);
            return new ServiceResult(true, "Request Rejected.");
        }
    }

    // --- ADMIN ACTIONS ---

    public ServiceResult unlockUser(int uid) {
        if(!isAdmin()) return new ServiceResult(false, "Unauthorized");
        userDAO.unlockAccount(uid);
        return new ServiceResult(true, "Account Unlocked.");
    }

    // --- REGISTRATION (Fixed Return Types) ---

    public RegistrationResult registerStudent(String u, String p, String r, String pr, String y) {
        if(!isAdmin()) return new RegistrationResult(false, "Unauthorized");
        if(userDAO.usernameExists(u)) return new RegistrationResult(false, "Username exists");
        if(new StudentDAO().rollExists(r)) return new RegistrationResult(false, "Roll number exists");

        Student s = UserFactory.createNewStudent(u, p, r, pr, y);
        return new StudentDAO().addStudent(s) != -1 ? new RegistrationResult(true, "Success") : new RegistrationResult(false, "Failed");
    }

    public RegistrationResult registerInstructor(String u, String p, String d) {
        if(!isAdmin()) return new RegistrationResult(false, "Unauthorized");
        if(userDAO.usernameExists(u)) return new RegistrationResult(false, "Username exists");
        Instructor i = UserFactory.createNewInstructor(u, p, d);
        return new InstructorDAO().addInstructor(i) != -1 ? new RegistrationResult(true, "Success") : new RegistrationResult(false, "Failed");
    }

    public RegistrationResult registerAdmin(String u, String p) {
        if(!isAdmin()) return new RegistrationResult(false, "Unauthorized");
        if(userDAO.usernameExists(u)) return new RegistrationResult(false, "Username exists");
        Admin a = UserFactory.createNewAdmin(u, p);
        return new AdminDAO().addAdmin(a) != -1 ? new RegistrationResult(true, "Success") : new RegistrationResult(false, "Failed");
    }

    public ServiceResult logout() {
        currentUser = null;
        currentUserRole = null;
        return new ServiceResult(true, "Logged out");
    }

    // Helpers
    public boolean isLoggedIn() { return currentUser != null; }
    public boolean isAdmin() { return currentUserRole == UserRole.ADMIN; }
    public boolean isStudent() { return currentUserRole == UserRole.STUDENT; }
    public boolean isInstructor() { return currentUserRole == UserRole.INSTRUCTOR; }
    public User getCurrentUser() { return currentUser; }
    public UserRole getCurrentUserRole() { return currentUserRole; }

    // DTOs
    public static class LoginResult {
        private boolean success;
        private String message;
        private User user;
        private UserRole role;
        public LoginResult(boolean s, String m, User u, UserRole r) { success=s; message=m; user=u; role=r; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public User getUser() { return user; }
        public UserRole getRole() { return role; }
    }

    public static class ServiceResult {
        private boolean success;
        private String message;
        public ServiceResult(boolean s, String m) { success=s; message=m; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class RegistrationResult extends ServiceResult {
        public RegistrationResult(boolean s, String m) { super(s, m); }
    }
}