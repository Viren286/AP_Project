package DAO;

import Constants.UserRole;
import CourseData.Course;
import Factory.UserFactory;
import Users.Instructor;
import Users.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class InstructorDAO {
    private UserDAO userDAO;

    public InstructorDAO() {
        this.userDAO = new UserDAO();
    }

    public int addInstructor(Instructor instructor) {
        int uid = userDAO.addUser(instructor, UserRole.INSTRUCTOR);
        if (uid == -1) return -1;

        String sql = "INSERT INTO instructors (uid, department) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.setString(2, instructor.getDepartment());
            if (stmt.executeUpdate() > 0) return uid;
        } catch (SQLException e) {
            userDAO.deleteUser(uid);
            e.printStackTrace();
        }
        return -1;
    }

    public Instructor getInstructorById(int uid) {
        User baseUser = userDAO.getUserById(uid);
        if (baseUser == null) return null;

        String sql = "SELECT department FROM instructors WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Instructor(
                        baseUser.getUid(), baseUser.getUsername(), baseUser.getPasswordHash(),
                        baseUser.getStatus(), rs.getString("department"), new ArrayList<>()
                );
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public boolean deleteInstructor(int uid) {
        String sql = "DELETE FROM instructors WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) { return false; }
        return userDAO.deleteUser(uid);
    }

    public List<Instructor> getAllInstructors() {
        List<Instructor> list = new ArrayList<>();
        String sql = "SELECT uid, department FROM instructors";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int uid = rs.getInt("uid");
                User base = userDAO.getUserById(uid);
                if (base != null) {
                    list.add(new Instructor(uid, base.getUsername(), base.getPasswordHash(),
                            base.getStatus(), rs.getString("department"), new ArrayList<>()));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }
}