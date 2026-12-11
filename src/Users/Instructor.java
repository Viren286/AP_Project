package Users;

import CourseData.Course;
import java.util.ArrayList;
import java.util.List;

/**
 * Instructor class - can teach courses and grade students
 */
public class Instructor extends User {
    private String department;
    private List<Course> courses;  // Courses taught by this instructor

    /**
     * Constructor for new Instructor
     * WHEN USED: Creating a new instructor account during registration
     *
     * @param username Username
     * @param password Plain text password (will be hashed by User constructor)
     * @param department Department name (e.g., "Computer Science")
     */
    public Instructor(String username, String password, String department) throws IllegalArgumentException {
        super(username, password);

        if (department == null) {
            throw new IllegalArgumentException("department given to be null");
        } else if (department.isEmpty()) {
            throw new IllegalArgumentException("department given to be empty");
        }

        this.department = department;
        this.courses = new ArrayList<>();
    }

    /**
     * Constructor for existing Instructor (from database)
     * WHEN USED: Loading instructor from database via InstructorDAO
     *
     * @param id Instructor's user ID
     * @param username Username
     * @param passwordHash BCrypt hashed password
     * @param status Account status (0=active, 1=inactive)
     * @param department Department name
     * @param courses List of courses taught
     */
    public Instructor(int id, String username, String passwordHash, int status,
                      String department, List<Course> courses) {
        super(id, username, passwordHash, status);
        this.department = department;
        this.courses = courses != null ? courses : new ArrayList<>();
    }

    /// Getters
    public String getDepartment() {
        return department;
    }

    public List<Course> getCourses() {
        return courses;
    }

    /// Setters
    public void setDepartment(String department) throws IllegalArgumentException {
        if (department == null) {
            throw new IllegalArgumentException("department given to be null");
        } else if (department.isEmpty()) {
            throw new IllegalArgumentException("department given to be empty");
        }
        this.department = department;
    }

    public void setCourses(List<Course> courses) throws IllegalArgumentException {
        if (courses == null) {
            throw new IllegalArgumentException("courses given to be null");
        }
        this.courses = courses;
    }
}