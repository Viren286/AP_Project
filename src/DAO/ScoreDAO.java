package DAO;

import CourseData.Component;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/**
 * DAO for Scores table - handles student grade operations
 */
public class ScoreDAO {

    public boolean setScore(int studentId, int componentId, float score) {
        if (scoreExists(studentId, componentId)) {
            return updateScore(studentId, componentId, score);
        } else {
            return addScore(studentId, componentId, score);
        }
    }

    private boolean addScore(int studentId, int componentId, float score) {
        String sql = "INSERT INTO scores (student_id, component_id, score) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, componentId);
            stmt.setFloat(3, score);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Score added: Student " + studentId + ", Component " + componentId + ", Score " + score);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error adding score: " + e.getMessage());
        }

        return false;
    }

    private boolean updateScore(int studentId, int componentId, float score) {
        String sql = "UPDATE scores SET score = ? WHERE student_id = ? AND component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setFloat(1, score);
            stmt.setInt(2, studentId);
            stmt.setInt(3, componentId);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Score updated: Student " + studentId + ", Component " + componentId + ", Score " + score);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error updating score: " + e.getMessage());
        }

        return false;
    }

    public float getScore(int studentId, int componentId) {
        String sql = "SELECT score FROM scores WHERE student_id = ? AND component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, componentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getFloat("score");
            }

        } catch (SQLException e) {
            System.err.println("Error fetching score: " + e.getMessage());
        }

        return -1;
    }

    public boolean deleteScore(int studentId, int componentId) {
        String sql = "DELETE FROM scores WHERE student_id = ? AND component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, componentId);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Score deleted: Student " + studentId + ", Component " + componentId);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error deleting score: " + e.getMessage());
        }

        return false;
    }

    public boolean scoreExists(int studentId, int componentId) {
        String sql = "SELECT COUNT(*) FROM scores WHERE student_id = ? AND component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, componentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.err.println("Error checking score existence: " + e.getMessage());
        }

        return false;
    }

    public Map<Component, Float> getStudentScoresInCourse(int studentId, int courseId) {
        Map<Component, Float> scores = new HashMap<>();
        String sql = "SELECT sc.score, c.* FROM scores sc " +
                "JOIN components c ON sc.component_id = c.cpid " +
                "WHERE sc.student_id = ? AND c.course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Component component = new Component(
                        rs.getInt("cpid"),
                        rs.getString("name"),
                        rs.getFloat("max_marks"),
                        rs.getFloat("weightage")
                );
                scores.put(component, rs.getFloat("score"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching course scores: " + e.getMessage());
        }

        return scores;
    }

    public Map<Integer, Float> getComponentScores(int componentId) {
        Map<Integer, Float> scores = new HashMap<>();
        String sql = "SELECT student_id, score FROM scores WHERE component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, componentId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                scores.put(rs.getInt("student_id"), rs.getFloat("score"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching component scores: " + e.getMessage());
        }

        return scores;
    }

    public float calculateFinalGrade(int studentId, int courseId) {
        String sql = "SELECT SUM((sc.score / c.max_marks) * c.weightage) as final_grade " +
                "FROM scores sc " +
                "JOIN components c ON sc.component_id = c.cpid " +
                "WHERE sc.student_id = ? AND c.course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setInt(2, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getFloat("final_grade");
            }

        } catch (SQLException e) {
            System.err.println("Error calculating final grade: " + e.getMessage());
        }

        return -1;
    }

    public float getComponentAverage(int componentId) {
        String sql = "SELECT AVG(score) as avg_score FROM scores WHERE component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, componentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getFloat("avg_score");
            }

        } catch (SQLException e) {
            System.err.println("Error calculating component average: " + e.getMessage());
        }

        return -1;
    }

    public Map<String, Float> getComponentStatistics(int componentId) {
        Map<String, Float> stats = new HashMap<>();
        String sql = "SELECT MIN(score) as min_score, MAX(score) as max_score, " +
                "AVG(score) as avg_score, COUNT(*) as count " +
                "FROM scores WHERE component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, componentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                stats.put("min", rs.getFloat("min_score"));
                stats.put("max", rs.getFloat("max_score"));
                stats.put("avg", rs.getFloat("avg_score"));
                stats.put("count", (float) rs.getInt("count"));
            }

        } catch (SQLException e) {
            System.err.println("Error fetching component statistics: " + e.getMessage());
        }

        return stats;
    }

    public int deleteStudentScores(int studentId) {
        String sql = "DELETE FROM scores WHERE student_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            int rowsAffected = stmt.executeUpdate();

            System.out.println("Deleted " + rowsAffected + " scores for student " + studentId);
            return rowsAffected;

        } catch (SQLException e) {
            System.err.println("Error deleting student scores: " + e.getMessage());
        }

        return 0;
    }

    public int deleteComponentScores(int componentId) {
        String sql = "DELETE FROM scores WHERE component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, componentId);
            int rowsAffected = stmt.executeUpdate();

            System.out.println("Deleted " + rowsAffected + " scores for component " + componentId);
            return rowsAffected;

        } catch (SQLException e) {
            System.err.println("Error deleting component scores: " + e.getMessage());
        }

        return 0;
    }

    public int getGradedCount(int componentId) {
        String sql = "SELECT COUNT(*) FROM scores WHERE component_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, componentId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("Error counting graded students: " + e.getMessage());
        }

        return 0;
    }
}