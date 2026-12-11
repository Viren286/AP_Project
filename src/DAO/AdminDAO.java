package DAO;

import Constants.UserRole;
import Users.Admin;
import Users.User;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AdminDAO {
    private UserDAO userDAO = new UserDAO();

    public int addAdmin(Admin admin) {
        return userDAO.addUser(admin, UserRole.ADMIN);
    }

    public Admin getAdminById(int uid) {
        User u = userDAO.getUserById(uid);
        if(u == null) return null;
        return new Admin(u.getUid(), u.getUsername(), u.getPasswordHash(), u.getStatus());
    }

    public boolean deleteAdmin(int uid) {
        return userDAO.deleteUser(uid);
    }

    public List<Admin> getAllAdmins() {
        List<Admin> admins = new ArrayList<>();
        // Need to query Auth DB directly for type
        String sql = "SELECT * FROM users WHERE user_type = ?";
        try(Connection conn = DatabaseConnection.getAuthConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, UserRole.ADMIN.getIndex());
            ResultSet rs = stmt.executeQuery();
            while(rs.next()) {
                admins.add(new Admin(rs.getInt("uid"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getInt("status")));
            }
        } catch(SQLException e) { e.printStackTrace(); }
        return admins;
    }
}