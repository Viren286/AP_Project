package Service;

import CourseData.Component;
import CourseData.Course;
import DAO.*;
import Users.Student;
import Users.User;

import java.util.*;

public class GradeService {
    private ScoreDAO scoreDAO;
    private ComponentDAO componentDAO;
    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private EnrollmentDAO enrollmentDAO;
    private MaintenanceService maintenanceService;

    // Constant must match the one used in Instructor Dashboard
    private static final String FINAL_COMP_NAME = "FINAL_OVERALL";

    public GradeService() {
        this.scoreDAO = new ScoreDAO();
        this.componentDAO = new ComponentDAO();
        this.studentDAO = new StudentDAO();
        this.courseDAO = new CourseDAO();
        this.enrollmentDAO = new EnrollmentDAO();
    }

    public void setMaintenanceService(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    public ServiceResult assignGrade(int studentId, int componentId, float score, User currentUser) {
        try {
            if (maintenanceService != null) {
                MaintenanceService.ValidationResult validation =
                        maintenanceService.validateWriteOperation(currentUser, "Grade entry");
                if (!validation.isAllowed()) return new ServiceResult(false, validation.getMessage());
            }

            Component component = componentDAO.getComponentById(componentId);
            if (component == null) return new ServiceResult(false, "Component not found");

            if (score < 0) return new ServiceResult(false, "Score cannot be negative");
            if (score > component.getMaxMarks()) {
                return new ServiceResult(false, String.format("Score cannot exceed maximum marks (%.2f)", component.getMaxMarks()));
            }

            Student student = studentDAO.getStudentById(studentId);
            if (student == null) return new ServiceResult(false, "Student not found");

            boolean success = scoreDAO.setScore(studentId, componentId, score);
            if (!success) return new ServiceResult(false, "Failed to assign grade");

            return new ServiceResult(true, String.format("Grade assigned: %.2f/%.2f for %s", score, component.getMaxMarks(), component.getName()));

        } catch (Exception e) {
            e.printStackTrace();
            return new ServiceResult(false, "System error while assigning grade");
        }
    }

    public GPAResult calculateGPA(int studentId) {
        try {
            Student student = studentDAO.getStudentById(studentId);
            if (student == null) return new GPAResult(false, "Student not found", -1, 0, new ArrayList<>());

            List<Course> courses = student.getCourses();
            if (courses.isEmpty()) return new GPAResult(true, "No courses enrolled", 0.0f, 0, new ArrayList<>());

            float totalGradePoints = 0;
            int totalCredits = 0;
            List<CourseGrade> courseGrades = new ArrayList<>();

            for (Course course : courses) {
                // FIX: Prioritize the Instructor's computed FINAL_OVERALL score
                List<Component> components = componentDAO.getComponentsByCourse(course.getCid());

                float gradePoint = 0.0f;
                String letterGrade = "--";
                float finalScore = 0.0f; // Raw percentage
                boolean officialGradeFound = false;

                // 1. Try to find the official grade saved by instructor
                for(Component c : components) {
                    if(c.getName().equals(FINAL_COMP_NAME)) {
                        float savedPoint = scoreDAO.getScore(studentId, c.getId());
                        if(savedPoint != -1) {
                            gradePoint = savedPoint;
                            letterGrade = getLetterFromPoint(savedPoint);
                            finalScore = savedPoint * 10; // Approximate % for display (Point is out of 10)
                            officialGradeFound = true;
                        }
                        break;
                    }
                }

                // 2. If no official grade, calculate temporary weighted average
                if(!officialGradeFound) {
                    float calculatedSum = scoreDAO.calculateFinalGrade(studentId, course.getCid());
                    if(calculatedSum >= 0) {
                        finalScore = calculatedSum;
                        letterGrade = convertRawToLetter(finalScore);
                        gradePoint = convertLetterToPoint(letterGrade);
                    } else {
                        // No grades yet
                        letterGrade = "N/A";
                        gradePoint = 0.0f;
                    }
                }

                // Only include in GPA if a valid grade exists (not N/A or --)
                if (!letterGrade.equals("N/A") && !letterGrade.equals("--")) {
                    totalGradePoints += gradePoint * course.getCredits();
                    totalCredits += course.getCredits();
                }

                courseGrades.add(new CourseGrade(
                        course.getCode(),
                        course.getName(),
                        course.getCredits(),
                        finalScore,
                        letterGrade,
                        gradePoint
                ));
            }

            float gpa = totalCredits > 0 ? totalGradePoints / totalCredits : 0.0f;
            return new GPAResult(true, "Success", gpa, totalCredits, courseGrades);

        } catch (Exception e) {
            e.printStackTrace();
            return new GPAResult(false, "System error while calculating GPA", -1, 0, new ArrayList<>());
        }
    }

    public TranscriptResult generateTranscript(int studentId) {
        try {
            Student student = studentDAO.getStudentById(studentId);
            if (student == null) return new TranscriptResult(false, "Student not found", null);

            GPAResult gpaResult = calculateGPA(studentId);
            if (!gpaResult.isSuccess()) return new TranscriptResult(false, gpaResult.getMessage(), null);

            Transcript transcript = new Transcript(
                    student.getUsername(),
                    student.getRoll(),
                    student.getProgram(),
                    student.getYear(),
                    gpaResult.getCourseGrades(),
                    gpaResult.getTotalCredits(),
                    gpaResult.getGpa()
            );

            return new TranscriptResult(true, "Success", transcript);

        } catch (Exception e) {
            e.printStackTrace();
            return new TranscriptResult(false, "System error", null);
        }
    }

    // --- Helpers for Grade Conversion ---

    // Used when we have the Grade Point (10.0) and need the Letter (A+)
    private String getLetterFromPoint(float point) {
        if (point >= 10.0) return "A+"; // or A
        if (point >= 9.0) return "A-";
        if (point >= 8.0) return "B";
        if (point >= 7.0) return "B-";
        if (point >= 6.0) return "C";
        if (point >= 5.0) return "D";
        return "F";
    }

    // Used for fallback calculation (Raw % -> Letter)
    // Note: These are default thresholds used ONLY if instructor hasn't computed grades
    private String convertRawToLetter(float score) {
        if (score >= 90) return "A";
        else if (score >= 85) return "A-";
        else if (score >= 80) return "B+";
        else if (score >= 75) return "B";
        else if (score >= 70) return "B-";
        else if (score >= 65) return "C+";
        else if (score >= 60) return "C";
        else if (score >= 55) return "C-";
        else if (score >= 50) return "D";
        else return "F";
    }

    private float convertLetterToPoint(String letter) {
        switch (letter) {
            case "A": case "A+": return 10.0f;
            case "A-": return 9.0f;
            case "B+": case "B": return 8.0f;
            case "B-": return 7.0f;
            case "C+": case "C": return 6.0f;
            case "C-": return 5.0f; // Standard variation
            case "D": return 4.0f; // Pass
            case "F": return 0.0f;
            default: return 0.0f;
        }
    }

    // --- Boilerplate for other methods ---

    public ComponentStatsResult getComponentStatistics(int componentId) {
        try {
            Component component = componentDAO.getComponentById(componentId);
            if (component == null) return new ComponentStatsResult(false, "Component not found", null, null);
            Map<String, Float> stats = scoreDAO.getComponentStatistics(componentId);
            return new ComponentStatsResult(true, "Success", component, stats);
        } catch (Exception e) { return new ComponentStatsResult(false, "System error", null, null); }
    }

    // DTOs
    public static class ServiceResult {
        private boolean success; private String message;
        public ServiceResult(boolean s, String m) { success=s; message=m; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
    public static class CourseGradesResult {
        private boolean success; private String message; private Course course; private Map<Component, Float> scores; private float finalGrade;
        public CourseGradesResult(boolean s, String m, Course c, Map<Component, Float> sc, float fg) { success=s; message=m; course=c; scores=sc; finalGrade=fg; }
        public boolean isSuccess() { return success; }
    }
    public static class GPAResult {
        private boolean success; private String message; private float gpa; private int totalCredits; private List<CourseGrade> courseGrades;
        public GPAResult(boolean s, String m, float g, int tc, List<CourseGrade> cg) { success=s; message=m; gpa=g; totalCredits=tc; courseGrades=cg; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public float getGpa() { return gpa; }
        public int getTotalCredits() { return totalCredits; }
        public List<CourseGrade> getCourseGrades() { return courseGrades; }
    }
    public static class CourseGrade {
        private String courseCode; private String courseName; private int credits; private float finalScore; private String letterGrade; private float gradePoint;
        public CourseGrade(String cc, String cn, int c, float fs, String lg, float gp) { courseCode=cc; courseName=cn; credits=c; finalScore=fs; letterGrade=lg; gradePoint=gp; }
        public String getCourseCode() { return courseCode; }
        public String getCourseName() { return courseName; }
        public int getCredits() { return credits; }
        public float getFinalScore() { return finalScore; }
        public String getLetterGrade() { return letterGrade; }
        public float getGradePoint() { return gradePoint; }
    }
    public static class TranscriptResult {
        private boolean success; private String message; private Transcript transcript;
        public TranscriptResult(boolean s, String m, Transcript t) { success=s; message=m; transcript=t; }
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Transcript getTranscript() { return transcript; }
    }
    public static class Transcript {
        private String studentName, roll, program, year; private List<CourseGrade> courseGrades; private int totalCredits; private float gpa;
        public Transcript(String n, String r, String p, String y, List<CourseGrade> cg, int tc, float g) { studentName=n; roll=r; program=p; year=y; courseGrades=cg; totalCredits=tc; gpa=g; }
        public String getStudentName() { return studentName; }
        public String getRoll() { return roll; }
        public String getProgram() { return program; }
        public String getYear() { return year; }
        public List<CourseGrade> getCourseGrades() { return courseGrades; }
        public int getTotalCredits() { return totalCredits; }
        public float getGpa() { return gpa; }
    }
    public static class ComponentStatsResult {
        private boolean success; private String message; private Component component; private Map<String, Float> statistics;
        public ComponentStatsResult(boolean s, String m, Component c, Map<String, Float> st) { success=s; message=m; component=c; statistics=st; }
    }
}