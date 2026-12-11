package DAO;

import CourseData.Component;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO for Components table - handles grading component operations
 */
public class ComponentDAO {

    /**
     * Add a new component to a course
     * WHEN USED: When instructor sets up grading structure for course
     *
     * @param courseId Course ID
     * @param component Component object
     * @return Generated cpid, or -1 if failed
     */
    public int addComponent(int courseId, Component component) {
        String sql = "INSERT INTO components (course_id, name, max_marks, weightage) VALUES (?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, courseId);
            stmt.setString(2, component.getName());
            stmt.setFloat(3, component.getMaxMarks());
            stmt.setFloat(4, component.getWeightage());

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                ResultSet generatedKeys = stmt.getGeneratedKeys();
                if (generatedKeys.next()) {
                    int cpid = generatedKeys.getInt(1);
                    System.out.println("Component added successfully with CPID: " + cpid);
                    return cpid;
                }
            }

        } catch (SQLException e) {
            System.err.println("Error adding component: " + e.getMessage());
        }

        return -1;
    }

    /**
     * Get component by ID
     * WHEN USED: To fetch component details for grading
     *
     * @param cpid Component ID
     * @return Component object
     */
    public Component getComponentById(int cpid) {
        String sql = "SELECT * FROM components WHERE cpid = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cpid);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return new Component(
                        rs.getInt("cpid"),
                        rs.getString("name"),
                        rs.getFloat("max_marks"),
                        rs.getFloat("weightage")
                );
            }

        } catch (SQLException e) {
            System.err.println("Error fetching component by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get all components for a course
     * WHEN USED: Display grading breakdown, calculate final grades
     *
     * @param courseId Course ID
     * @return List of components
     */
    public List<Component> getComponentsByCourse(int courseId) {
        List<Component> components = new ArrayList<>();
        String sql = "SELECT * FROM components WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Component component = new Component(
                        rs.getInt("cpid"),
                        rs.getString("name"),
                        rs.getFloat("max_marks"),
                        rs.getFloat("weightage")
                );
                components.add(component);
            }

        } catch (SQLException e) {
            System.err.println("Error fetching components by course: " + e.getMessage());
        }

        return components;
    }

    /**
     * Update component information
     * WHEN USED: When instructor modifies grading structure
     *
     * @param component Component object with updated info
     * @return true if successful
     */
    public boolean updateComponent(Component component) {
        String sql = "UPDATE components SET name = ?, max_marks = ?, weightage = ? WHERE cpid = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, component.getName());
            stmt.setFloat(2, component.getMaxMarks());
            stmt.setFloat(3, component.getWeightage());
            stmt.setInt(4, component.getId());

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Component updated successfully: CPID " + component.getId());
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error updating component: " + e.getMessage());
        }

        return false;
    }

    /**
     * Delete component
     * WHEN USED: When instructor removes a grading component
     * Note: This cascades to delete all scores for this component
     *
     * @param cpid Component ID
     * @return true if successful
     */
    public boolean deleteComponent(int cpid) {
        String sql = "DELETE FROM components WHERE cpid = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cpid);
            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                System.out.println("Component deleted successfully: CPID " + cpid);
                return true;
            }

        } catch (SQLException e) {
            System.err.println("Error deleting component: " + e.getMessage());
        }

        return false;
    }

    /**
     * Get total weightage for course components
     * WHEN USED: Validate grading structure (should sum to 100)
     *
     * @param courseId Course ID
     * @return Total weightage
     */
    public float getTotalWeightage(int courseId) {
        String sql = "SELECT SUM(weightage) as total FROM components WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getFloat("total");
            }

        } catch (SQLException e) {
            System.err.println("Error calculating total weightage: " + e.getMessage());
        }

        return 0.0f;
    }

    /**
     * Check if weightage is valid (sums to 100)
     * WHEN USED: Before saving component changes
     *
     * @param courseId Course ID
     * @return true if weightage sums to 100
     */
    public boolean isWeightageValid(int courseId) {
        float total = getTotalWeightage(courseId);
        return Math.abs(total - 100.0f) < 0.01f; // Allow small floating point error
    }

    /**
     * Get component count for course
     * WHEN USED: Display course statistics
     *
     * @param courseId Course ID
     * @return Number of components
     */
    public int getComponentCount(int courseId) {
        String sql = "SELECT COUNT(*) FROM components WHERE course_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("Error counting components: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Check if component exists for course
     * WHEN USED: Prevent duplicate component names
     *
     * @param courseId Course ID
     * @param componentName Component name
     * @return true if component exists
     */
    public boolean componentExists(int courseId, String componentName) {
        String sql = "SELECT COUNT(*) FROM components WHERE course_id = ? AND name = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, courseId);
            stmt.setString(2, componentName);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (SQLException e) {
            System.err.println("Error checking component existence: " + e.getMessage());
        }

        return false;
    }
}