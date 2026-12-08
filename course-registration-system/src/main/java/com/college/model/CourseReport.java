package com.college.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregated course-wise registration report entry built using Java Collections & Stream API.
 */
public class CourseReport implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Course course;
    private final ArrayList<Registration> registrations;

    public CourseReport(Course course, List<Registration> registrations) {
        this.course = course;
        this.registrations = (registrations == null)
                ? new ArrayList<>()
                : new ArrayList<>(registrations);
    }

    public Course getCourse() {
        return course;
    }

    public List<Registration> getRegistrations() {
        return Collections.unmodifiableList(registrations);
    }

    public int getRegisteredCount() {
        return registrations.size();
    }

    public int getOccupancyPercent() {
        if (course == null || course.getTotalSeats() <= 0) {
            return 0;
        }
        return (int) Math.round((registrations.size() * 100.0) / course.getTotalSeats());
    }
}
