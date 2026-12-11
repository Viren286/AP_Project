package DAO;

import CourseData.Course;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for Enrollments table - handles student course enrollments
 */
public class EnrollmentDAO {

    /**
     * Enroll student in course
     * WHEN USED: When student adds a course
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return Generated enrollment_id, or -1 if failed
     */
    public int enrollStudent(int studentId, int courseId) {
        String sql = "INSERT INTO enrollments (student_id, course_id) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    int enrollmentId = generatedKeys.getInt(1);
                    System.out.println("Student " + studentId + " enrolled in course " + courseId);
                    return enrollmentId;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error enrolling student: " + e.getMessage());
        }

        return -1;
    }

    /**
     * Drop student from course
     * WHEN USED: When student drops a course
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return true if successful
     */
    public boolean dropEnrollment(int studentId, int courseId) {
        String sql = "DELETE FROM enrollments WHERE student_id = ? AND course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Student " + studentId + " dropped course " + courseId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error dropping enrollment: " + e.getMessage());
        }

        return false;
    }

    /**
     * Check if student is enrolled in course
     * WHEN USED: Before allowing enrollment, checking access to course materials
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return true if enrolled
     */
    public boolean isEnrolled(int studentId, int courseId) {
        String sql = "SELECT COUNT(*) FROM enrollments WHERE student_id = ? AND course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.err.println("Error checking enrollment: " + e.getMessage());
        }

        return false;
    }

    /**
     * Get all students enrolled in a course
     * WHEN USED: Instructor viewing class roster
     *
     * @param courseId Course ID
     * @return List of student IDs
     */
    public List<Integer> getEnrolledStudents(int courseId) {
        List<Integer> studentIds = new ArrayList<>();
        String sql = "SELECT student_id FROM enrollments WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                studentIds.add(rs.getInt("student_id"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching enrolled students: " + e.getMessage());
        }

        return studentIds;
    }

    /**
     * Get list of courses a student is enrolled in
     *
     * @param studentId Student's user ID
     * @return List of enrolled courses
     */
    public List<Course> getEnrolledCourses(int studentId) {
        List<Course> courses = new ArrayList<>();
        // FIX: Pass 1 - Eagerly extract all CIDs first and close the connection
        List<Integer> cids = new ArrayList<>();
        String sql = "SELECT course_id FROM enrollments WHERE student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                cids.add(rs.getInt("course_id"));
            }
            // Connection closes here via try-with-resources
        } catch (SQLException e) {
            System.err.println("Error fetching enrolled courses (Pass 1): " + e.getMessage());
            return courses;
        }

        // Pass 2: Now iterate over the collected CIDs and safely call CourseDAO
        CourseDAO courseDAO = new CourseDAO();
        for (int cid : cids) {
            Course course = courseDAO.getCourseById(cid); // This opens its own safe connection
            if (course != null) {
                courses.add(course);
            }
        }

        return courses;
    }

    /**
     * Get enrollment details
     * WHEN USED: Display enrollment date, generate reports
     *
     * @param enrollmentId Enrollment ID
     * @return Array: [studentId, courseId, enrollmentDate]
     */
    public Object[] getEnrollmentDetails(int enrollmentId) {
        String sql = "SELECT student_id, course_id, enrollment_date FROM enrollments WHERE enrollment_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, enrollmentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new Object[]{
                        rs.getInt("student_id"),
                        rs.getInt("course_id"),
                        rs.getTimestamp("enrollment_date")
                };
            }

        } catch (SQLException e) {
            System.err.println("Error fetching enrollment details: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get enrollment count for student
     * WHEN USED: Check if student has reached enrollment limit
     *
     * @param studentId Student's user ID
     * @return Number of enrolled courses
     */
    public int getEnrollmentCount(int studentId) {
        String sql = "SELECT COUNT(*) FROM enrollments WHERE student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("Error counting enrollments: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Get enrollment count for course
     * WHEN USED: Check course capacity
     *
     * @param courseId Course ID
     * @return Number of enrolled students
     */
    public int getCourseEnrollmentCount(int courseId) {
        String sql = "SELECT COUNT(*) FROM enrollments WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("Error counting course enrollments: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Get recent enrollments
     * WHEN USED: Admin dashboard showing recent activity
     *
     * @param limit Number of records to fetch
     * @return List of enrollment IDs
     */
    public List<Integer> getRecentEnrollments(int limit) {
        List<Integer> enrollmentIds = new ArrayList<>();
        String sql = "SELECT enrollment_id FROM enrollments ORDER BY enrollment_date DESC LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                enrollmentIds.add(rs.getInt("enrollment_id"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching recent enrollments: " + e.getMessage());
        }

        return enrollmentIds;
    }

    /**
     * Drop all enrollments for a student
     * WHEN USED: When student withdraws from all courses
     *
     * @param studentId Student's user ID
     * @return Number of dropped enrollments
     */
    public int dropAllEnrollments(int studentId) {
        String sql = "DELETE FROM enrollments WHERE student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            int rowsAffected = stmt.executeUpdate();

            System.out.println("Dropped " + rowsAffected + " enrollments for student " + studentId);
            return rowsAffected;

        } catch (SQLException e) {
            System.err.println("Error dropping all enrollments: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Drop all enrollments for a course
     * WHEN USED: When course is cancelled
     *
     * @param courseId Course ID
     * @return Number of dropped enrollments
     */
    public int dropAllCourseEnrollments(int courseId) {
        String sql = "DELETE FROM enrollments WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            int rowsAffected = stmt.executeUpdate();

            System.out.println("Dropped " + rowsAffected + " enrollments for course " + courseId);
            return rowsAffected;

        } catch (SQLException e) {
            System.err.println("Error dropping course enrollments: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Get enrollment ID
     * WHEN USED: To get enrollment_id for a specific student-course pair
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return Enrollment ID, or -1 if not found
     */
    public int getEnrollmentId(int studentId, int courseId) {
        String sql = "SELECT enrollment_id FROM enrollments WHERE student_id = ? AND course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("enrollment_id");
            }

        } catch (SQLException e) {
            System.err.println("Error getting enrollment ID: " + e.getMessage());
        }

        return -1;
    }
}