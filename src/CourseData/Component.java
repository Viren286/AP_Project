package CourseData;

import java.util.Objects;

public class Component {
    private int cpid;
    private String name;
    private float maxMarks;
    private float weightage;


    /**
     * Constructor for new Component
     */
    public Component(String name, float maxMarks, float weightage) throws IllegalArgumentException {
        if (name == null) {
            throw new IllegalArgumentException("name given to be null");
        }
        else if (name.isEmpty()) {
            throw new IllegalArgumentException("name given to be empty");
        }
        if (maxMarks <= 0) {
            throw new IllegalArgumentException("maxMarks given to be <= 0");
        }
        else if (weightage <= 0) {
            throw new IllegalArgumentException("weightage given to be <= 0");
        }

        this.cpid = -1;   // Set by DB
        this.name = name;
        this.maxMarks = maxMarks;
        this.weightage = weightage;
    }

    /**
     * Constructor for existing Component
     */
    public  Component(int id, String name, float maxMarks, float weightage) {
        this.cpid = id;
        this.name = name;
        this.maxMarks = maxMarks;
        this.weightage = weightage;
    }


    /// Getters
    public int getId() {return cpid;}
    public String getName() {return name;}
    public float getMaxMarks() {return maxMarks;}
    public float getWeightage() {return weightage;}

    /// Setters
    public void setName(String name) throws IllegalArgumentException {
        if (name == null) {
            throw new IllegalArgumentException("name given to be null");
        }
        else if (name.isEmpty()) {
            throw new IllegalArgumentException("name given to be empty");
        }
        this.name = name;
    }

    public void setMaxMarks(float maxMarks) throws  IllegalArgumentException {
        if (maxMarks <= 0) {
            throw new IllegalArgumentException("maxMarks given to be <= 0");
        }
        this.maxMarks = maxMarks;
    }

    public void setWeightage(float weightage) throws IllegalArgumentException {
        if (weightage <= 0) {
            throw new IllegalArgumentException("weightage given to be <= 0");
        }
        this.weightage = weightage;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Component component = (Component) o;
        return cpid == component.cpid &&
                Float.compare(component.maxMarks, maxMarks) == 0 &&
                Float.compare(component.weightage, weightage) == 0 &&
                Objects.equals(name, component.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cpid, name, maxMarks, weightage);
    }
}
