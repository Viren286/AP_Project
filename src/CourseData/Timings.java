package CourseData;

import Constants.DayOfWeek;

import java.time.Duration;
import java.time.LocalTime;

public class Timings {
    private DayOfWeek day;
    private LocalTime startTime;
    private Duration duration;

    /* No need for multiple constructors */
    public Timings(DayOfWeek day, LocalTime startTime, Duration duration) {
        this.day = day;
        this.startTime = startTime;
        this.duration = duration;
    }

    /// Getters
    public DayOfWeek getDay() {
        return day;
    }
    public LocalTime getStartTime() {
        return startTime;
    }
    public Duration getDuration() {
        return duration;
    }

    /// Setters
    public void setDay(DayOfWeek day) {
        this.day = day;
    }
    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }
    public void setDuration(Duration duration) {
        this.duration = duration;
    }

    @Override
    public String toString() {
        return "Timings{" + "day=" + day + ", startTime=" + startTime + ", duration=" + duration + '}';
    }
}
