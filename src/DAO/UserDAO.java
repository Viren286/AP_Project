package DAO;

import Constants.UserRole;
import Users.Student;
import Users.User;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class UserDAO {

    public int addUser(User user, UserRole userType) {
        String sql = "INSERT INTO users (username, password_hash, user_type, status) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPasswordHash());
            stmt.setInt(3, userType.getIndex());
            stmt.setInt(4, user.getStatus());
            if (stmt.executeUpdate() > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return -1;
    }

    public User getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapResultSetToUser(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public User getUserById(int uid) {
        String sql = "SELECT * FROM users WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return mapResultSetToUser(rs);
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    // --- LOCKOUT LOGIC ---

    public void incrementFailedAttempts(int uid) {
        String sql = "UPDATE users SET failed_attempts = failed_attempts + 1 WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void resetFailedAttempts(int uid) {
        String sql = "UPDATE users SET failed_attempts = 0 WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void lockAccount(int uid) {
        // Status 2 = Locked
        String sql = "UPDATE users SET status = 2 WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void unlockAccount(int uid) {
        // Status 0 = Active, Reset attempts
        String sql = "UPDATE users SET status = 0, failed_attempts = 0 WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // ---------------------

    public boolean usernameExists(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    // Used for manual password change (Admin approval or direct)
    public boolean updatePasswordHash(int uid, String newHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newHash);
            stmt.setInt(2, uid);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean deleteUser(int uid) {
        String sql = "DELETE FROM users WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public UserRole getUserType(int uid) {
        String sql = "SELECT user_type FROM users WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getAuthConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return UserRole.fromIndex(rs.getInt("user_type"));
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public User getCompleteUserById(int uid) {
        UserRole role = getUserType(uid);
        if (role == null) return null;
        switch (role) {
            case STUDENT: return new StudentDAO().getStudentById(uid);
            case INSTRUCTOR: return new InstructorDAO().getInstructorById(uid);
            case ADMIN: return new AdminDAO().getAdminById(uid);
            default: return null;
        }
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        // Status 2 = Locked
        return new Student(rs.getInt("uid"), rs.getString("username"), rs.getString("password_hash"), rs.getInt("status"), "", "", "", new ArrayList<>(), new HashMap<>());
    }
}