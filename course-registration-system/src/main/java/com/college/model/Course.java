package com.college.model;

import java.io.Serializable;

/**
 * POJO representing a Course in the {@code courses} table.
 */
public class Course implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String name;
    private String instructor;
    private String duration;
    private int totalSeats;
    private int availableSeats;

    public Course() {
    }

    public Course(int id, String name, String instructor, String duration, int totalSeats, int availableSeats) {
        this.id = id;
        this.name = name;
        this.instructor = instructor;
        this.duration = duration;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getInstructor() {
        return instructor;
    }

    public void setInstructor(String instructor) {
        this.instructor = instructor;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public void setAvailableSeats(int availableSeats) {
        this.availableSeats = availableSeats;
    }

    public int getEnrolledCount() {
        return Math.max(0, totalSeats - availableSeats);
    }

    public int getOccupancyPercent() {
        if (totalSeats <= 0) {
            return 0;
        }
        return (int) Math.round((getEnrolledCount() * 100.0) / totalSeats);
    }

    public boolean isFull() {
        return availableSeats <= 0;
    }
}
