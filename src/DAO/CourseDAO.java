package DAO;

import Constants.DayOfWeek;
import CourseData.Component;
import CourseData.Course;
import CourseData.Timings;

import java.sql.*;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class CourseDAO {

    public int addCourse(Course course) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getErpConnection();
            conn.setAutoCommit(false);

            String courseSql = "INSERT INTO courses (code, name, description, credits, instructor_id, section, seats) VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement courseStmt = conn.prepareStatement(courseSql, Statement.RETURN_GENERATED_KEYS);
            courseStmt.setString(1, course.getCode());
            courseStmt.setString(2, course.getName());
            courseStmt.setString(3, course.getDescription());
            courseStmt.setInt(4, course.getCredits());
            courseStmt.setInt(5, course.getInstructorID());
            courseStmt.setString(6, course.getSection());
            courseStmt.setInt(7, course.getSeats());

            if (courseStmt.executeUpdate() == 0) { conn.rollback(); return -1; }

            ResultSet rs = courseStmt.getGeneratedKeys();
            int cid = rs.next() ? rs.getInt(1) : -1;
            if (cid == -1) { conn.rollback(); return -1; }

            if (course.getTimings() != null) {
                String timeSql = "INSERT INTO timings (course_id, day_of_week, start_time, duration) VALUES (?, ?, ?, ?)";
                PreparedStatement timeStmt = conn.prepareStatement(timeSql);
                for (Timings t : course.getTimings()) {
                    timeStmt.setInt(1, cid);
                    timeStmt.setInt(2, t.getDay().getIndex());
                    timeStmt.setTime(3, Time.valueOf(t.getStartTime()));
                    timeStmt.setTime(4, Time.valueOf(LocalTime.ofSecondOfDay(t.getDuration().getSeconds())));
                    timeStmt.addBatch();
                }
                timeStmt.executeBatch();
            }
            conn.commit();
            return cid;
        } catch (SQLException e) {
            if(conn != null) try { conn.rollback(); } catch(Exception ex) {}
            e.printStackTrace();
        } finally {
            if(conn != null) try { conn.setAutoCommit(true); conn.close(); } catch(Exception ex) {}
        }
        return -1;
    }

    public Course getCourseById(int cid) {
        String sql = "SELECT * FROM courses WHERE cid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cid);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new Course(
                        rs.getInt("cid"), rs.getString("code"), rs.getString("name"),
                        rs.getString("description"), rs.getInt("credits"), rs.getInt("instructor_id"),
                        getCourseComponents(cid), rs.getString("section"), rs.getInt("seats"),
                        getCourseTimings(cid)
                );
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return null;
    }

    public List<Course> getAllCourses() {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT cid FROM courses";
        try (Connection conn = DatabaseConnection.getErpConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Course c = getCourseById(rs.getInt("cid"));
                if (c != null) courses.add(c);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return courses;
    }

    public List<Course> getCoursesByInstructor(int instructorId) {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT cid FROM courses WHERE instructor_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, instructorId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Course c = getCourseById(rs.getInt("cid"));
                if (c != null) courses.add(c);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return courses;
    }

    public List<Course> searchCoursesByName(String term) {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT cid FROM courses WHERE name LIKE ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + term + "%");
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Course c = getCourseById(rs.getInt("cid"));
                if (c != null) courses.add(c);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return courses;
    }

    public List<Course> getCoursesByCode(String code) {
        List<Course> courses = new ArrayList<>();
        String sql = "SELECT cid FROM courses WHERE code = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Course c = getCourseById(rs.getInt("cid"));
                if(c!=null) courses.add(c);
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return courses;
    }

    public boolean updateCourse(Course c) {
        String sql = "UPDATE courses SET code=?, name=?, description=?, credits=?, instructor_id=?, section=?, seats=? WHERE cid=?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, c.getCode()); stmt.setString(2, c.getName());
            stmt.setString(3, c.getDescription()); stmt.setInt(4, c.getCredits());
            stmt.setInt(5, c.getInstructorID()); stmt.setString(6, c.getSection());
            stmt.setInt(7, c.getSeats()); stmt.setInt(8, c.getCid());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public boolean deleteCourse(int cid) {
        String sql = "DELETE FROM courses WHERE cid = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cid);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) { e.printStackTrace(); }
        return false;
    }

    public List<Timings> getCourseTimings(int cid) {
        List<Timings> list = new ArrayList<>();
        String sql = "SELECT * FROM timings WHERE course_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cid);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Timings(
                        DayOfWeek.fromIndex(rs.getInt("day_of_week")),
                        rs.getTime("start_time").toLocalTime(),
                        Duration.ofSeconds(rs.getTime("duration").toLocalTime().toSecondOfDay())
                ));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public void deleteCourseTimings(int cid) {
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM timings WHERE course_id=?")) {
            stmt.setInt(1, cid);
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void addCourseTiming(int cid, Timings t) {
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement("INSERT INTO timings (course_id, day_of_week, start_time, duration) VALUES (?,?,?,?)")) {
            stmt.setInt(1, cid); stmt.setInt(2, t.getDay().getIndex());
            stmt.setTime(3, Time.valueOf(t.getStartTime()));
            stmt.setTime(4, Time.valueOf(LocalTime.ofSecondOfDay(t.getDuration().getSeconds())));
            stmt.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public List<Component> getCourseComponents(int cid) {
        List<Component> list = new ArrayList<>();
        String sql = "SELECT * FROM components WHERE course_id = ?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cid);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new Component(rs.getInt("cpid"), rs.getString("name"), rs.getFloat("max_marks"), rs.getFloat("weightage")));
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return list;
    }

    public int getAvailableSeats(int cid) {
        String sql = "SELECT seats - (SELECT COUNT(*) FROM enrollments WHERE course_id=?) as avail FROM courses WHERE cid=?";
        try (Connection conn = DatabaseConnection.getErpConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, cid); stmt.setInt(2, cid);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) { e.printStackTrace(); }
        return 0;
    }
}