package Service;

import Constants.DayOfWeek;
import CourseData.Component;
import CourseData.Course;
import CourseData.Timings;
import DAO.*;
import Users.Student;
import Users.User;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CourseService - Handles course and enrollment logic
 * WHEN USED: Course catalog, enrollment, schedule management
 * UPDATED: Now includes maintenance mode checks
 */
public class CourseService {
    private CourseDAO courseDAO;
    private ComponentDAO componentDAO;
    private EnrollmentDAO enrollmentDAO;
    private StudentDAO studentDAO;
    private InstructorDAO instructorDAO;
    private MaintenanceService maintenanceService;

    // Configuration
    private static final int MAX_CREDITS = 24;  // Maximum credits per semester
    private static final int MAX_COURSES = 8;   // Maximum courses per semester

    public CourseService() {
        this.courseDAO = new CourseDAO();
        this.componentDAO = new ComponentDAO();
        this.enrollmentDAO = new EnrollmentDAO();
        this.studentDAO = new StudentDAO();
        this.instructorDAO = new InstructorDAO();
    }

    /**
     * Set maintenance service (must be called after AuthService is created)
     */
    public void setMaintenanceService(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    /**
     * Get all available courses
     * WHEN USED: Course catalog page
     *
     * @return List of all courses
     */
    public List<Course> getAllCourses() {
        return courseDAO.getAllCourses();
    }

    /**
     * Get course details by ID
     * WHEN USED: View course details page
     *
     * @param courseId Course ID
     * @return CourseDetailsResult with course info
     */
    public CourseDetailsResult getCourseDetails(int courseId) {
        try {
            Course course = courseDAO.getCourseById(courseId);
            if (course == null) {
                return new CourseDetailsResult(false, "Course not found", null, 0, 0);
            }

            int enrollmentCount = enrollmentDAO.getCourseEnrollmentCount(courseId);
            int availableSeats = courseDAO.getAvailableSeats(courseId);

            return new CourseDetailsResult(true, "Success", course, enrollmentCount, availableSeats);

        } catch (Exception e) {
            System.err.println("Error getting course details: " + e.getMessage());
            return new CourseDetailsResult(false, "System error", null, 0, 0);
        }
    }

    /**
     * Enroll student in course with all validations
     * WHEN USED: When student clicks "Enroll" button
     * UPDATED: Now checks maintenance mode
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return EnrollmentResult with success status and message
     */
    public EnrollmentResult enrollStudent(int studentId, int courseId) {
        try {
            // Step 0: Check maintenance mode
            if (maintenanceService != null) {
                Student student = studentDAO.getStudentById(studentId);
                MaintenanceService.ValidationResult validation =
                        maintenanceService.validateWriteOperation(student, "Course enrollment");

                if (!validation.isAllowed()) {
                    return new EnrollmentResult(false, validation.getMessage());
                }
            }

            // Step 1: Validate student exists
            Student student = studentDAO.getStudentById(studentId);
            if (student == null) {
                return new EnrollmentResult(false, "Student not found");
            }

            // Step 2: Validate course exists
            Course course = courseDAO.getCourseById(courseId);
            if (course == null) {
                return new EnrollmentResult(false, "Course not found");
            }

            // Step 3: Check if already enrolled
            if (enrollmentDAO.isEnrolled(studentId, courseId)) {
                return new EnrollmentResult(false, "Already enrolled in this course");
            }

            // Step 4: Check available seats
            int availableSeats = courseDAO.getAvailableSeats(courseId);
            if (availableSeats <= 0) {
                return new EnrollmentResult(false, "Course is full (0 seats available)");
            }

            // Step 5: Check credit limit
            int currentCredits = studentDAO.getTotalCredits(studentId);
            if (currentCredits + course.getCredits() > MAX_CREDITS) {
                return new EnrollmentResult(false,
                        String.format("Credit limit exceeded (Current: %d, Adding: %d, Max: %d)",
                                currentCredits, course.getCredits(), MAX_CREDITS));
            }

            // Step 6: Check course limit
            int currentCourses = enrollmentDAO.getEnrollmentCount(studentId);
            if (currentCourses >= MAX_COURSES) {
                return new EnrollmentResult(false,
                        String.format("Maximum course limit reached (%d/%d)", currentCourses, MAX_COURSES));
            }

            // Step 7: Check schedule conflicts
            List<Course> enrolledCourses = studentDAO.getEnrolledCourses(studentId);
            ConflictCheckResult conflictCheck = checkScheduleConflict(enrolledCourses, course);
            if (!conflictCheck.isSuccess()) {
                return new EnrollmentResult(false, "Schedule conflict: " + conflictCheck.getMessage());
            }

            // Step 8: Enroll student
            int enrollmentId = enrollmentDAO.enrollStudent(studentId, courseId);
            if (enrollmentId == -1) {
                return new EnrollmentResult(false, "Enrollment failed. Please try again.");
            }

            // Step 9: Return success
            return new EnrollmentResult(true,
                    String.format("Successfully enrolled in %s (Credits: %d)",
                            course.getName(), course.getCredits()));

        } catch (Exception e) {
            System.err.println("Enrollment error: " + e.getMessage());
            e.printStackTrace();
            return new EnrollmentResult(false, "System error during enrollment");
        }
    }

    /**
     * Drop course enrollment
     * WHEN USED: When student clicks "Drop Course" button
     * UPDATED: Now checks maintenance mode
     *
     * @param studentId Student's user ID
     * @param courseId Course ID
     * @return ServiceResult with success status
     */
    public ServiceResult dropCourse(int studentId, int courseId) {
        try {
            // Step 0: Check maintenance mode
            if (maintenanceService != null) {
                Student student = studentDAO.getStudentById(studentId);
                MaintenanceService.ValidationResult validation =
                        maintenanceService.validateWriteOperation(student, "Course drop");

                if (!validation.isAllowed()) {
                    return new ServiceResult(false, validation.getMessage());
                }
            }

            // Step 1: Check if enrolled
            if (!enrollmentDAO.isEnrolled(studentId, courseId)) {
                return new ServiceResult(false, "Not enrolled in this course");
            }

            // Step 2: Get course info for message
            Course course = courseDAO.getCourseById(courseId);

            // Step 3: Drop enrollment
            boolean success = enrollmentDAO.dropEnrollment(studentId, courseId);
            if (!success) {
                return new ServiceResult(false, "Failed to drop course");
            }

            // Step 4: Return success
            String message = course != null ?
                    "Successfully dropped " + course.getName() :
                    "Successfully dropped course";
            return new ServiceResult(true, message);

        } catch (Exception e) {
            System.err.println("Drop course error: " + e.getMessage());
            return new ServiceResult(false, "System error while dropping course");
        }
    }

    /**
     * Check for schedule conflicts between courses
     * WHEN USED: During enrollment validation
     *
     * @param enrolledCourses Currently enrolled courses
     * @param newCourse Course to enroll in
     * @return ConflictCheckResult with conflict details
     */
    public ConflictCheckResult checkScheduleConflict(List<Course> enrolledCourses, Course newCourse) {
        try {
            List<Timings> newTimings = newCourse.getTimings();

            for (Course enrolled : enrolledCourses) {
                List<Timings> enrolledTimings = enrolled.getTimings();

                for (Timings newTiming : newTimings) {
                    for (Timings enrolledTiming : enrolledTimings) {
                        // Check if same day
                        if (newTiming.getDay() == enrolledTiming.getDay()) {
                            // Check time overlap
                            LocalTime newStart = newTiming.getStartTime();
                            LocalTime newEnd = newStart.plus(newTiming.getDuration());

                            LocalTime enrolledStart = enrolledTiming.getStartTime();
                            LocalTime enrolledEnd = enrolledStart.plus(enrolledTiming.getDuration());

                            // Check if times overlap
                            if (timesOverlap(newStart, newEnd, enrolledStart, enrolledEnd)) {
                                String message = String.format(
                                        "Conflicts with %s on %s (%s - %s)",
                                        enrolled.getName(),
                                        newTiming.getDay().getShortName(),
                                        enrolledStart,
                                        enrolledEnd
                                );
                                return new ConflictCheckResult(false, message);
                            }
                        }
                    }
                }
            }

            return new ConflictCheckResult(true, "No conflicts");

        } catch (Exception e) {
            System.err.println("Conflict check error: " + e.getMessage());
            return new ConflictCheckResult(false, "Error checking conflicts");
        }
    }

    /**
     * Helper method to check if two time ranges overlap
     */
    private boolean timesOverlap(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        return start1.isBefore(end2) && start2.isBefore(end1);
    }

    /**
     * Search courses by name or code
     * WHEN USED: Course search functionality
     *
     * @param searchTerm Search term
     * @return List of matching courses
     */
    public List<Course> searchCourses(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return new ArrayList<>();
        }

        List<Course> results = new ArrayList<>();

        // Search by code
        results.addAll(courseDAO.getCoursesByCode(searchTerm.trim()));

        // Search by name
        results.addAll(courseDAO.searchCoursesByName(searchTerm.trim()));

        // Remove duplicates
        List<Course> uniqueResults = new ArrayList<>();
        for (Course course : results) {
            boolean exists = false;
            for (Course unique : uniqueResults) {
                if (unique.getCid() == course.getCid()) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                uniqueResults.add(course);
            }
        }

        return uniqueResults;
    }

    /**
     * Get courses by instructor
     * WHEN USED: View instructor's courses
     *
     * @param instructorId Instructor's user ID
     * @return List of courses
     */
    public List<Course> getCoursesByInstructor(int instructorId) {
        return courseDAO.getCoursesByInstructor(instructorId);
    }

    /**
     * Create new course (instructor/admin only)
     * WHEN USED: Create Course form
     * UPDATED: Now checks maintenance mode
     *
     * @param code Course code
     * @param name Course name
     * @param description Course description
     * @param credits Number of credits
     * @param instructorId Instructor ID
     * @param section Section
     * @param seats Number of seats
     * @param timings List of timings
     * @param currentUser User creating the course
     * @return CourseCreationResult with course ID
     */
    public CourseCreationResult createCourse(String code, String name, String description,
                                             int credits, int instructorId, String section,
                                             int seats, List<Timings> timings, User currentUser) {
        try {
            // Check maintenance mode
            if (maintenanceService != null) {
                MaintenanceService.ValidationResult validation =
                        maintenanceService.validateWriteOperation(currentUser, "Course creation");

                if (!validation.isAllowed()) {
                    return new CourseCreationResult(false, validation.getMessage(), -1);
                }
            }

            // Validate inputs
            if (code == null || code.trim().isEmpty()) {
                return new CourseCreationResult(false, "Course code cannot be empty", -1);
            }
            if (name == null || name.trim().isEmpty()) {
                return new CourseCreationResult(false, "Course name cannot be empty", -1);
            }
            if (description == null || description.trim().isEmpty()) {
                return new CourseCreationResult(false, "Description cannot be empty", -1);
            }
            if (credits <= 0) {
                return new CourseCreationResult(false, "Credits must be positive", -1);
            }
            if (seats <= 0) {
                return new CourseCreationResult(false, "Seats must be positive", -1);
            }
            if (timings == null || timings.isEmpty()) {
                return new CourseCreationResult(false, "Course must have at least one timing", -1);
            }

            // Verify instructor exists
            if (instructorDAO.getInstructorById(instructorId) == null) {
                return new CourseCreationResult(false, "Instructor not found", -1);
            }

            // Create course object
            Course course = new Course(code, name, description, credits, instructorId,
                    section, seats, timings);

            // Add to database
            int courseId = courseDAO.addCourse(course);
            if (courseId == -1) {
                return new CourseCreationResult(false, "Failed to create course", -1);
            }

            return new CourseCreationResult(true, "Course created successfully", courseId);

        } catch (IllegalArgumentException e) {
            return new CourseCreationResult(false, "Validation error: " + e.getMessage(), -1);
        } catch (Exception e) {
            System.err.println("Course creation error: " + e.getMessage());
            e.printStackTrace();
            return new CourseCreationResult(false, "System error during course creation", -1);
        }
    }

    /**
     * Add grading component to course
     * WHEN USED: Setup course grading structure
     * UPDATED: Now checks maintenance mode
     *
     * @param courseId Course ID
     * @param name Component name
     * @param maxMarks Maximum marks
     * @param weightage Weightage (percentage)
     * @param currentUser User adding the component
     * @return ServiceResult with success status
     */
    public ServiceResult addComponent(int courseId, String name, float maxMarks,
                                      float weightage, User currentUser) {
        try {
            // Check maintenance mode
            if (maintenanceService != null) {
                MaintenanceService.ValidationResult validation =
                        maintenanceService.validateWriteOperation(currentUser, "Component addition");

                if (!validation.isAllowed()) {
                    return new ServiceResult(false, validation.getMessage());
                }
            }

            // Validate inputs
            if (name == null || name.trim().isEmpty()) {
                return new ServiceResult(false, "Component name cannot be empty");
            }
            if (maxMarks <= 0) {
                return new ServiceResult(false, "Max marks must be positive");
            }
            if (weightage <= 0) {
                return new ServiceResult(false, "Weightage must be positive");
            }

            // Check if component already exists
            if (componentDAO.componentExists(courseId, name)) {
                return new ServiceResult(false, "Component with this name already exists");
            }

            // Check total weightage won't exceed 100
            float currentTotal = componentDAO.getTotalWeightage(courseId);
            if (currentTotal + weightage > 100.01f) {  // Small tolerance for floating point
                return new ServiceResult(false,
                        String.format("Total weightage would exceed 100%% (Current: %.2f%%, Adding: %.2f%%)",
                                currentTotal, weightage));
            }

            // Create and add component
            Component component = new Component(name, maxMarks, weightage);
            int cpid = componentDAO.addComponent(courseId, component);

            if (cpid == -1) {
                return new ServiceResult(false, "Failed to add component");
            }

            return new ServiceResult(true, "Component added successfully");

        } catch (Exception e) {
            System.err.println("Add component error: " + e.getMessage());
            return new ServiceResult(false, "System error while adding component");
        }
    }

    /**
     * Get student's enrolled courses
     * WHEN USED: Student dashboard - My Courses page
     *
     * @param studentId Student's user ID
     * @return List of enrolled courses
     */
    public List<Course> getStudentCourses(int studentId) {
        return studentDAO.getEnrolledCourses(studentId);
    }

    /**
     * Get students enrolled in a course
     * WHEN USED: Instructor viewing class roster
     *
     * @param courseId Course ID
     * @return List of student IDs
     */
    public List<Integer> getEnrolledStudents(int courseId) {
        return enrollmentDAO.getEnrolledStudents(courseId);
    }

    /**
     * Get course statistics
     * WHEN USED: Display course info
     *
     * @param courseId Course ID
     * @return CourseStats object
     */
    public CourseStats getCourseStatistics(int courseId) {
        try {
            Course course = courseDAO.getCourseById(courseId);
            if (course == null) {
                return null;
            }

            int totalSeats = course.getSeats();
            int enrolledCount = enrollmentDAO.getCourseEnrollmentCount(courseId);
            int availableSeats = courseDAO.getAvailableSeats(courseId);
            int componentCount = componentDAO.getComponentCount(courseId);
            boolean gradingComplete = componentDAO.isWeightageValid(courseId);

            return new CourseStats(totalSeats, enrolledCount, availableSeats,
                    componentCount, gradingComplete);

        } catch (Exception e) {
            System.err.println("Error getting course statistics: " + e.getMessage());
            return null;
        }
    }

    // Inner classes for return types
    public static class CourseDetailsResult {
        private boolean success;
        private String message;
        private Course course;
        private int enrollmentCount;
        private int availableSeats;

        public CourseDetailsResult(boolean success, String message, Course course,
                                   int enrollmentCount, int availableSeats) {
            this.success = success;
            this.message = message;
            this.course = course;
            this.enrollmentCount = enrollmentCount;
            this.availableSeats = availableSeats;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Course getCourse() { return course; }
        public int getEnrollmentCount() { return enrollmentCount; }
        public int getAvailableSeats() { return availableSeats; }
    }

    public static class EnrollmentResult {
        private boolean success;
        private String message;

        public EnrollmentResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class ConflictCheckResult {
        private boolean success;
        private String message;

        public ConflictCheckResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class CourseCreationResult {
        private boolean success;
        private String message;
        private int courseId;

        public CourseCreationResult(boolean success, String message, int courseId) {
            this.success = success;
            this.message = message;
            this.courseId = courseId;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getCourseId() { return courseId; }
    }

    public static class ServiceResult {
        private boolean success;
        private String message;

        public ServiceResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }

    public static class CourseStats {
        private int totalSeats;
        private int enrolledCount;
        private int availableSeats;
        private int componentCount;
        private boolean gradingComplete;

        public CourseStats(int totalSeats, int enrolledCount, int availableSeats,
                           int componentCount, boolean gradingComplete) {
            this.totalSeats = totalSeats;
            this.enrolledCount = enrolledCount;
            this.availableSeats = availableSeats;
            this.componentCount = componentCount;
            this.gradingComplete = gradingComplete;
        }

        public int getTotalSeats() { return totalSeats; }
        public int getEnrolledCount() { return enrolledCount; }
        public int getAvailableSeats() { return availableSeats; }
        public int getComponentCount() { return componentCount; }
        public boolean isGradingComplete() { return gradingComplete; }
    }
}