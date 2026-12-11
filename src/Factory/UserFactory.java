package Factory;

import Constants.UserRole;
import Users.Admin;
import Users.Instructor;
import Users.Student;
import Users.User;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Factory class to create appropriate User subclass based on UserRole
 * Handles the creation of User objects retrieved from database
 */
public class UserFactory {

    /**
     * Create a User object from database data (existing user)
     * WHEN USED: When retrieving users from database in UserDAO methods
     *
     * This creates a LIGHTWEIGHT user object with only authentication data.
     * For complete objects with all details, use specific DAOs:
     * - StudentDAO.getStudentById() for Student with courses and scores
     * - InstructorDAO.getInstructorById() for Instructor with courses
     * - AdminDAO.getAdminById() for Admin
     *
     * @param uid User ID from database
     * @param username Username
     * @param passwordHash BCrypt hashed password
     * @param status Account status (0=active, 1=inactive)
     * @param userType Type of user (from user_type column)
     * @return Appropriate User subclass (Student/Instructor/Admin)
     * @throws IllegalArgumentException if userType is invalid
     */
    public static User createExistingUser(int uid, String username, String passwordHash,
                                          int status, int userType) throws IllegalArgumentException {
        UserRole role = UserRole.fromIndex(userType);

        switch (role) {
            case STUDENT:
                // Create lightweight Student (no courses, no scores)
                // Use "existing user" constructor with empty collections
                return new Student(
                        uid,
                        username,
                        passwordHash,
                        status,
                        "",  // roll - to be filled by StudentDAO
                        "",  // program - to be filled by StudentDAO
                        "",  // year - to be filled by StudentDAO
                        new ArrayList<>(),  // courses - empty for now
                        new HashMap<>()     // scores - empty for now
                );

            case INSTRUCTOR:
                // Create lightweight Instructor
                // Use "existing user" constructor
                return new Instructor(
                        uid,
                        username,
                        passwordHash,
                        status,
                        "",
                        new ArrayList<>()
                );

            case ADMIN:
                // Create lightweight Admin
                // Use "existing user" constructor
                return new Admin(
                        uid,
                        username,
                        passwordHash,
                        status
                );

            default:
                throw new IllegalArgumentException("Invalid user type: " + userType);
        }
    }

    /**
     * Create a User object from database data with UserRole enum
     * WHEN USED: When you already have UserRole instead of int
     *
     * @param uid User ID from database
     * @param username Username
     * @param passwordHash BCrypt hashed password
     * @param status Account status (0=active, 1=inactive)
     * @param role UserRole enum
     * @return Appropriate User subclass (Student/Instructor/Admin)
     * @throws IllegalArgumentException if role is invalid
     */
    public static User createExistingUser(int uid, String username, String passwordHash,
                                          int status, UserRole role) throws IllegalArgumentException {
        return createExistingUser(uid, username, passwordHash, status, role.getIndex());
    }

    /**
     * Create a complete Student object from database (with all details)
     * WHEN USED: In StudentDAO.getStudentById() to create full Student
     *
     * @param uid User ID
     * @param username Username
     * @param passwordHash Password hash
     * @param status Account status
     * @param roll Roll number
     * @param program Program name
     * @param year Academic year
     * @param courses List of enrolled courses
     * @param scores Map of component scores
     * @return Complete Student object
     */
    public static Student createCompleteStudent(int uid, String username, String passwordHash,
                                                int status, String roll, String program,
                                                String year, ArrayList courses, HashMap scores) {
        return new Student(uid, username, passwordHash, status, roll, program, year, courses, scores);
    }

    /**
     * Create a new Student for registration (not yet in database)
     * WHEN USED: During student registration in StudentDAO.addStudent()
     *
     * Uses the "new user" constructor that hashes the password
     *
     * @param username Username
     * @param password Plain text password (will be hashed)
     * @param roll Roll number
     * @param program Program name
     * @param year Academic year
     * @return New Student object ready to be inserted
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public static Student createNewStudent(String username, String password, String roll,
                                           String program, String year) throws IllegalArgumentException {
        return new Student(username, password, roll, program, year);
    }

    /**
     * Create a complete Instructor object from database (with all details)
     * WHEN USED: In InstructorDAO.getInstructorById() to create full Instructor
     *
     * @param uid User ID
     * @param username Username
     * @param passwordHash Password hash
     * @param status Account status
     * @param department Department name
     * @param courses List of courses taught
     * @return Complete Instructor object
     */
    public static Instructor createCompleteInstructor(int uid, String username, String passwordHash,
                                                      int status, String department, ArrayList courses) {
        return new Instructor(uid, username, passwordHash, status, department, courses);
    }

    /**
     * Create a new Instructor for registration (not yet in database)
     * WHEN USED: During instructor registration in InstructorDAO.addInstructor()
     *
     * @param username Username
     * @param password Plain text password (will be hashed)
     * @param department Department name
     * @return New Instructor object ready to be inserted
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public static Instructor createNewInstructor(String username, String password,
                                                 String department) throws IllegalArgumentException {
        return new Instructor(username, password, department);
    }

    /**
     * Create a complete Admin object from database
     * WHEN USED: In AdminDAO.getAdminById() to create Admin
     *
     * @param uid User ID
     * @param username Username
     * @param passwordHash Password hash
     * @param status Account status
     * @return Complete Admin object
     */
    public static Admin createCompleteAdmin(int uid, String username, String passwordHash, int status) {
        return new Admin(uid, username, passwordHash, status);
    }

    /**
     * Create a new Admin for registration (not yet in database)
     * WHEN USED: During admin creation in AdminDAO.addAdmin()
     *
     * @param username Username
     * @param password Plain text password (will be hashed)
     * @return New Admin object ready to be inserted
     * @throws IllegalArgumentException if any parameter is invalid
     */
    public static Admin createNewAdmin(String username, String password) throws IllegalArgumentException {
        return new Admin(username, password);
    }
}