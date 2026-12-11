package CourseData;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.*;

/**
 * Course class contains course details
 */
public class Course {
    private int cid;                            /* Unique identity of the course */
    private String code;                        /* Course code (e.g. CSE201) which may not be unique (Two different profs taking same course) */
    private String name;                        /* Name of the course */
    private String description;                 /* Description of the course */
    private int credits;                        /* Credits obtained by completing the code */
    private int instructorID;                   /* Unique Identity of the instructor. Same Instructor can take multiple courses. */
    private String section;                     /* Section for which this course is taken */
    private List<Component> components;         /* List of all grading component objects of the course */
    private int seats;                          /* Number of seats of course */
    private List<Timings> timings;              /* Days on which course class is conducted */


    /**
     * Constructor for new Course
     */
    public Course(String code,
                  String name,
                  String description,
                  int credits,
                  int instructorID,
                  String section,
                  int seats,
                  List<Timings> timings) throws IllegalArgumentException {
        if (code == null) {
            throw new IllegalArgumentException("code given to be null");
        }
        else if (code.isEmpty()) {
            throw new IllegalArgumentException("code given to be empty");
        }
        else if (name == null) {
            throw new IllegalArgumentException("name given to be null");
        }
        if (description == null) {
            throw new IllegalArgumentException("description given to be null");
        }
        else if (description.isEmpty()) {
            throw new IllegalArgumentException("description given to be empty");
        }
        if  (credits <= 0) {
            throw new IllegalArgumentException("credits given to be <= 0");
        }
        if (section == null) {
            throw new IllegalArgumentException("section given to be null");
        }
        else if (section.isEmpty()) {
            throw new IllegalArgumentException("section given to be empty");
        }
        if (seats <= 0) {
            throw new IllegalArgumentException("seats given to be <= 0");
        }
        if (timings == null) {
            throw new IllegalArgumentException("timings given to be null");
        }

        this.cid = -1;  // To be assigned by the DB
        this.code = code;
        this.name = name;
        this.description = description;
        this.credits = credits;
        this.instructorID = instructorID;
        this.section = section;
        this.seats = seats;
        this.timings = timings;
    }

    /**
     * Constructor for existing Course
     */
    public Course(int cid,
                  String code,
                  String name,
                  String description,
                  int credits,
                  int instructorID,
                  List<Component> components,
                  String section,
                  int seats,
                  List<Timings> timings) throws IllegalArgumentException {
        this.cid = cid;
        this.code = code;
        this.name = name;
        this.description = description;
        this.credits = credits;
        this.instructorID = instructorID;
        this.components = components;
        this.section = section;
        this.seats = seats;
        this.timings = timings;
    }


    /// Getters
    public int getCid() {
        return cid;
    }
    public String getCode() {
        return code;
    }
    public String getName() {
        return name;
    }
    public String getDescription() {
        return description;
    }
    public int getCredits() {
        return credits;
    }
    public int getInstructorID() {
        return instructorID;
    }
    public List<Component> getComponents() {
        return components;
    }
    public String getSection() {
        return section;
    }
    public int getSeats() {
        return seats;
    }
    public List<Timings> getTimings() {
        return timings;
    }


    /// Setters
    public void setCode(String code) throws IllegalArgumentException {
        if (code == null) {
            throw new IllegalArgumentException("code given to be empty");
        }
        else if (code.isEmpty()) {
            throw new IllegalArgumentException("code given to be empty");
        }
        this.code = code;
    }
    public void setName(String name) throws IllegalArgumentException {
        if (name == null) {
            throw new IllegalArgumentException("name given to be empty");
        }
        else if (name.isEmpty()) {
            throw new IllegalArgumentException("name given to be empty");
        }
        this.name = name;
    }
    public void setDescription(String description) throws IllegalArgumentException {
        if (description == null) {
            throw new IllegalArgumentException("description given to be empty");
        }
        else if (description.isEmpty()) {
            throw new IllegalArgumentException("description given to be empty");
        }
        this.description = description;
    }
    public void setCredits(int credits) throws IllegalArgumentException {
        if (credits <= 0) {
            throw new IllegalArgumentException("credits given to be <= 0");
        }
        this.credits = credits;
    }
    public void setInstructorID(int instructorID) throws IllegalArgumentException {
        if (instructorID <= 0) {
            throw new IllegalArgumentException("instructorID given to be <= 0");
        }
        this.instructorID = instructorID;
    }
    public void setComponents(List<Component> components) throws IllegalArgumentException {
        if (components == null) {
            throw new IllegalArgumentException("components given to be empty");
        }
        this.components = components;
    }
    public void setSection(String section) throws IllegalArgumentException {
        if (section == null) {
            throw new IllegalArgumentException("section given to be empty");
        }
        else if (section.isEmpty()) {
            throw new IllegalArgumentException("section given to be empty");
        }
        this.section = section;
    }
    public void setSeats(int seats) throws IllegalArgumentException {
        if (seats <= 0) {
            throw new IllegalArgumentException("seats given to be <= 0");
        }
        this.seats = seats;
    }
    public void setTimings(List<Timings> timings) throws IllegalArgumentException {
        if (timings == null) {
            throw new IllegalArgumentException("timings given to be null");
        }
        this.timings = timings;
    }


    @Override
    public String toString() {
        return "Course [cid=" +
                cid +
                ", code=" +
                code +
                ", name=" +
                name +
                ", description=" +
                description +
                ", credits=" +
                credits +
                ", instructorID=" +
                instructorID +
                ", components=" +
                components +
                ", section=" +
                section +
                ", seats=" +
                seats +
                ", timings=" +
                timings +
                "]";
    }
}
