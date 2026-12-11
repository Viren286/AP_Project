package Users;

import CourseData.Component;
import CourseData.Course;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Student class contains their courses
 */
public class Student extends User {
    private String roll;
    private String program;
    private String year;
    private List<Course> courses;
    private Map<Component, Integer> scores;

    /**
     * Constructor for new Student (Registration)
     */
    public Student(String username, String password, String roll, String program, String year) throws IllegalArgumentException {
        super(username, password);
        if (roll == null) {
            throw new IllegalArgumentException("rollno given to be null");
        }
        else if (roll.isEmpty()) {
            throw new IllegalArgumentException("rollno given to be empty");
        }
        if (program == null) {
            throw new IllegalArgumentException("program given to be null");
        }
        else if (program.isEmpty()) {
            throw new IllegalArgumentException("program given to be empty");
        }
        if (year == null) {
            throw new IllegalArgumentException("year given to be null");
        }
        else if (year.isEmpty()) {
            throw new IllegalArgumentException("year given to be empty");
        }

        this.roll = roll;
        this.program = program;
        this.year = year;
        this.courses = new ArrayList<Course>();
        this.scores = new HashMap<Component, Integer>();
    }

    /**
     * Constructor for existing Student (from database)
     */
    public Student(int id,
                   String username,
                   String passwordHash,
                   int status,
                   String roll,
                   String program,
                   String year,
                   List<Course> courses,
                   Map<Component, Integer> scores) {
        super(id, username, passwordHash, status);
        this.roll = roll;
        this.program = program;
        this.year = year;
        this.courses = courses;
        this.scores = scores;
    }

    /// Getters
    public String getRoll() {
        return roll;
    }
    public String getProgram() {
        return program;
    }
    public String getYear() {
        return year;
    }
    public List<Course> getCourses() {
        return courses;
    }
    public Map<Component, Integer> getScores() {
        return scores;
    }

    /// Setters
    public void setRoll(String roll) throws IllegalArgumentException {
        if  (roll == null) {
            throw new IllegalArgumentException("rollno given to be null");
        }
        else if (roll.isEmpty()) {
            throw new IllegalArgumentException("rollno given to be empty");
        }
        this.roll = roll;
    }
    public void setProgram(String program) throws IllegalArgumentException {
        if (program == null) {
            throw new IllegalArgumentException("program given to be null");
        }
        else if (program.isEmpty()) {
            throw new IllegalArgumentException("program given to be empty");
        }
        this.program = program;
    }
    public void setYear(String year) throws IllegalArgumentException {
        if (year == null) {
            throw new IllegalArgumentException("year given to be null");
        }
        else if (year.isEmpty()) {
            throw new IllegalArgumentException("year given to be empty");
        }
        this.year = year;
    }
    public void setCourses(List<Course> courses) throws IllegalArgumentException {
        if (courses == null) {
            throw new IllegalArgumentException("courses given to be null");
        }
        this.courses = courses;
    }
    public void setScores(Map<Component, Integer> scores) throws IllegalArgumentException {
        if (scores == null) {
            throw new IllegalArgumentException("scores given to be null");
        }
        this.scores = scores;
    }
}