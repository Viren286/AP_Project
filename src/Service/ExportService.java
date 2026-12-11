package Service;

import CourseData.Component;
import CourseData.Course;
import DAO.*;
import Users.Student;
import com.opencsv.CSVWriter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;
public class ExportService {
    private GradeService gradeService;
    private StudentDAO studentDAO;
    private CourseDAO courseDAO;
    private ScoreDAO scoreDAO;

    public ExportService() {
        this.gradeService = new GradeService();
        this.studentDAO = new StudentDAO();
        this.courseDAO = new CourseDAO();
        this.scoreDAO = new ScoreDAO();
    }

    /**
     * Export student transcript to CSV
     * WHEN USED: Student downloads transcript
     *
     * @param studentId Student's user ID
     * @param filePath Path where CSV should be saved
     * @return ExportResult with success status and file path
     */
    public ExportResult exportTranscriptToCSV(int studentId, String filePath) {
        try {
            // Get transcript data
            GradeService.TranscriptResult transcriptResult = gradeService.generateTranscript(studentId);
            if (!transcriptResult.isSuccess()) {
                return new ExportResult(false, transcriptResult.getMessage(), null);
            }

            GradeService.Transcript transcript = transcriptResult.getTranscript();

            // Create CSV file
            File file = new File(filePath);
            FileWriter outputFile = new FileWriter(file);
            CSVWriter writer = new CSVWriter(outputFile);

            // Write header information
            String[] header1 = {"STUDENT TRANSCRIPT"};
            writer.writeNext(header1);
            writer.writeNext(new String[]{""}); // Empty line

            String[] studentInfo1 = {"Name:", transcript.getStudentName()};
            String[] studentInfo2 = {"Roll Number:", transcript.getRoll()};
            String[] studentInfo3 = {"Program:", transcript.getProgram()};
            String[] studentInfo4 = {"Year:", transcript.getYear()};
            writer.writeNext(studentInfo1);
            writer.writeNext(studentInfo2);
            writer.writeNext(studentInfo3);
            writer.writeNext(studentInfo4);
            writer.writeNext(new String[]{""}); // Empty line

            // Write course grades header
            String[] courseHeader = {"Course Code", "Course Name", "Credits", "Final Score",
                    "Letter Grade", "Grade Point"};
            writer.writeNext(courseHeader);

            // Write course grades
            for (GradeService.CourseGrade courseGrade : transcript.getCourseGrades()) {
                String[] courseRow = {
                        courseGrade.getCourseCode(),
                        courseGrade.getCourseName(),
                        String.valueOf(courseGrade.getCredits()),
                        String.format("%.2f", courseGrade.getFinalScore()),
                        courseGrade.getLetterGrade(),
                        String.format("%.2f", courseGrade.getGradePoint())
                };
                writer.writeNext(courseRow);
            }

            writer.writeNext(new String[]{""}); // Empty line

            // Write summary
            String[] summary1 = {"Total Credits:", String.valueOf(transcript.getTotalCredits())};
            String[] summary2 = {"CGPA:", String.format("%.2f", transcript.getGpa())};
            writer.writeNext(summary1);
            writer.writeNext(summary2);

            writer.close();

            return new ExportResult(true, "Transcript exported successfully", file.getAbsolutePath());

        } catch (IOException e) {
            System.err.println("Error exporting transcript to CSV: " + e.getMessage());
            return new ExportResult(false, "Failed to export transcript: " + e.getMessage(), null);
        } catch (Exception e) {
            System.err.println("Error exporting transcript: " + e.getMessage());
            e.printStackTrace();
            return new ExportResult(false, "System error during export", null);
        }
    }

    /**
     * Export course grades to CSV (for instructor)
     * WHEN USED: Instructor exports class grades
     *
     * @param courseId Course ID
     * @param filePath Path where CSV should be saved
     * @return ExportResult with success status
     */
    public ExportResult exportCourseGradesToCSV(int courseId, String filePath) {
        try {
            // Get course info
            Course course = courseDAO.getCourseById(courseId);
            if (course == null) {
                return new ExportResult(false, "Course not found", null);
            }

            // Get components
            List<Component> components = course.getComponents();
            if (components == null || components.isEmpty()) {
                return new ExportResult(false, "No grading components found for this course", null);
            }

            // Get enrolled students
            EnrollmentDAO enrollmentDAO = new EnrollmentDAO();
            List<Integer> studentIds = enrollmentDAO.getEnrolledStudents(courseId);

            // Create CSV file
            File file = new File(filePath);
            FileWriter outputFile = new FileWriter(file);
            CSVWriter writer = new CSVWriter(outputFile);

            // Write course header
            String[] header1 = {"COURSE GRADES: " + course.getCode() + " - " + course.getName()};
            writer.writeNext(header1);
            writer.writeNext(new String[]{""}); // Empty line

            // Build column headers
            List<String> headerList = new ArrayList<>();
            headerList.add("Roll Number");
            headerList.add("Student Name");

            for (Component component : components) {
                headerList.add(component.getName() + " (/" + component.getMaxMarks() + ")");
            }
            headerList.add("Final Grade (%)");
            headerList.add("Letter Grade");

            writer.writeNext(headerList.toArray(new String[0]));

            // Write student grades
            for (int studentId : studentIds) {
                Student student = studentDAO.getStudentById(studentId);
                if (student == null) continue;

                List<String> rowData = new ArrayList<>();
                rowData.add(student.getRoll());
                rowData.add(student.getUsername());

                // Add component scores
                for (Component component : components) {
                    float score = scoreDAO.getScore(studentId, component.getId());
                    if (score >= 0) {
                        rowData.add(String.format("%.2f", score));
                    } else {
                        rowData.add("N/A");
                    }
                }

                // Add final grade
                float finalGrade = scoreDAO.calculateFinalGrade(studentId, courseId);
                if (finalGrade >= 0) {
                    rowData.add(String.format("%.2f", finalGrade));
                    rowData.add(getLetterGrade(finalGrade));
                } else {
                    rowData.add("N/A");
                    rowData.add("N/A");
                }

                writer.writeNext(rowData.toArray(new String[0]));
            }

            writer.writeNext(new String[]{""}); // Empty line

            // Write statistics
            writer.writeNext(new String[]{"STATISTICS"});
            for (Component component : components) {
                Map<String, Float> stats = scoreDAO.getComponentStatistics(component.getId());
                String[] statsRow = {
                        component.getName() + " Stats:",
                        "Min: " + String.format("%.2f", stats.getOrDefault("min", 0f)),
                        "Max: " + String.format("%.2f", stats.getOrDefault("max", 0f)),
                        "Avg: " + String.format("%.2f", stats.getOrDefault("avg", 0f))
                };
                writer.writeNext(statsRow);
            }

            writer.close();

            return new ExportResult(true, "Grades exported successfully", file.getAbsolutePath());

        } catch (IOException e) {
            System.err.println("Error exporting grades to CSV: " + e.getMessage());
            return new ExportResult(false, "Failed to export grades: " + e.getMessage(), null);
        } catch (Exception e) {
            System.err.println("Error exporting grades: " + e.getMessage());
            e.printStackTrace();
            return new ExportResult(false, "System error during export", null);
        }
    }

    /**
     * Export course list to CSV
     * WHEN USED: Admin exports all courses
     *
     * @param filePath Path where CSV should be saved
     * @return ExportResult with success status
     */
    public ExportResult exportCourseListToCSV(String filePath) {
        try {
            List<Course> courses = courseDAO.getAllCourses();

            File file = new File(filePath);
            FileWriter outputFile = new FileWriter(file);
            CSVWriter writer = new CSVWriter(outputFile);

            // Write header
            String[] header = {"Course Code", "Course Name", "Credits", "Section",
                    "Total Seats", "Enrolled", "Available", "Instructor ID"};
            writer.writeNext(header);

            // Write courses
            EnrollmentDAO enrollmentDAO = new EnrollmentDAO();
            for (Course course : courses) {
                int enrolled = enrollmentDAO.getCourseEnrollmentCount(course.getCid());
                int available = course.getSeats() - enrolled;

                String[] row = {
                        course.getCode(),
                        course.getName(),
                        String.valueOf(course.getCredits()),
                        course.getSection(),
                        String.valueOf(course.getSeats()),
                        String.valueOf(enrolled),
                        String.valueOf(available),
                        String.valueOf(course.getInstructorID())
                };
                writer.writeNext(row);
            }

            writer.close();

            return new ExportResult(true, "Course list exported successfully", file.getAbsolutePath());

        } catch (IOException e) {
            System.err.println("Error exporting course list: " + e.getMessage());
            return new ExportResult(false, "Failed to export course list: " + e.getMessage(), null);
        } catch (Exception e) {
            System.err.println("Error exporting course list: " + e.getMessage());
            e.printStackTrace();
            return new ExportResult(false, "System error during export", null);
        }
    }

    /**
     * Helper method to convert numerical grade to letter grade
     */
    private String getLetterGrade(float score) {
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

    // Inner class for return type
    public static class ExportResult {
        private boolean success;
        private String message;
        private String filePath;

        public ExportResult(boolean success, String message, String filePath) {
            this.success = success;
            this.message = message;
            this.filePath = filePath;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public String getFilePath() { return filePath; }
    }
}