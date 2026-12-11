package DAO;

import Constants.UserRole;
import CourseData.Component;
import CourseData.Course;
import Users.Student;
import Users.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StudentDAO {
    private UserDAO userDAO;

    public StudentDAO() {
        this.userDAO = new UserDAO();
    }

    public int addStudent(Student student) {
        // 1. Add to AUTH DB
        int uid = userDAO.addUser(student, UserRole.STUDENT);
        if (uid == -1) return -1;

        // 2. Add to ERP DB
        String sql = "INSERT INTO students (uid, roll, program, year) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, uid);
            stmt.setString(2, student.getRoll());
            stmt.setString(3, student.getProgram());
            stmt.setString(4, student.getYear());

            if (stmt.executeUpdate() > 0) return uid;

        } catch (SQLException e) {
            userDAO.deleteUser(uid); // Rollback
            e.printStackTrace();
        }
        return -1;
    }

    public Student getStudentById(int uid) {
        User baseUser = userDAO.getUserById(uid);
        if (baseUser == null) return null;

        String sql = "SELECT roll, program, year FROM students WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, uid);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new Student(
                        baseUser.getUid(),
                        baseUser.getUsername(),
                        baseUser.getPasswordHash(),
                        baseUser.getStatus(),
                        rs.getString("roll"),
                        rs.getString("program"),
                        rs.getString("year"),
                        getEnrolledCourses(uid),
                        getStudentScores(uid)
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean deleteStudent(int uid) {
        String sql = "DELETE FROM students WHERE uid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, uid);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
        return userDAO.deleteUser(uid);
    }

    public List<Student> getAllStudents() {
        List<Student> students = new ArrayList<>();
        String sql = "SELECT uid, roll, program, year FROM students";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int uid = rs.getInt("uid");
                User base = userDAO.getUserById(uid);
                if (base != null) {
                    students.add(new Student(
                            uid, base.getUsername(), base.getPasswordHash(), base.getStatus(),
                            rs.getString("roll"), rs.getString("program"), rs.getString("year"),
                            new ArrayList<>(), new HashMap<>()
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return students;
    }

    // --- RESTORED MISSING METHODS ---

    public boolean rollExists(String roll) {
        String sql = "SELECT COUNT(*) FROM students WHERE roll = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roll);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Course> getEnrolledCourses(int studentId) {
        List<Integer> cids = new ArrayList<>();
        String sql = "SELECT course_id FROM enrollments WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) cids.add(rs.getInt("course_id"));
        } catch (SQLException e) { return new ArrayList<>(); }

        List<Course> courses = new ArrayList<>();
        CourseDAO cDao = new CourseDAO();
        for (int cid : cids) {
            Course c = cDao.getCourseById(cid);
            if (c != null) courses.add(c);
        }
        return courses;
    }

    public int getTotalCredits(int studentId) {
        String sql = "SELECT SUM(c.credits) as total FROM courses c JOIN enrollments e ON c.cid = e.course_id WHERE e.student_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
            if(rs.next()) return rs.getInt("total");
        } catch (SQLException e) {}
        return 0;
    }

    public Map<Component, Integer> getStudentScores(int studentId) {
        Map<Component, Integer> scores = new HashMap<>();
        String sql = "SELECT sc.score, c.* FROM scores sc JOIN components c ON sc.component_id = c.cpid WHERE sc.student_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Component c = new Component(rs.getInt("cpid"), rs.getString("name"), rs.getFloat("max_marks"), rs.getFloat("weightage"));
                scores.put(c, (int)rs.getFloat("score"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return scores;
    }
}