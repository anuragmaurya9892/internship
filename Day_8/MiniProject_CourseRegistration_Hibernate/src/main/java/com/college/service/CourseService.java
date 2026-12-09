package com.college.service;

import com.college.model.Course;
import com.college.model.CourseReport;
import com.college.model.Registration;
import com.college.model.Student;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Business service leveraging Java Collections ({@link List}, {@link Map}), Stream API,
 * Lambdas, and {@link Comparator} for course filtering, sorting, and admin report generation.
 */
public class CourseService {

    /**
     * Filters and sorts courses using Stream API and {@link Comparator}.
     *
     * @param courses       source list of courses
     * @param search        optional keyword matching course name or instructor
     * @param duration      optional exact duration filter (e.g., "6 Weeks")
     * @param onlyAvailable if true, restricts results to courses with {@code availableSeats > 0}
     * @param sortBy        sorting criterion: {@code name}, {@code seats_desc}, {@code seats_asc}, {@code duration}, {@code instructor}
     */
    public List<Course> filterAndSortCourses(
            List<Course> courses,
            String search,
            String duration,
            boolean onlyAvailable,
            String sortBy) {

        String query = (search == null) ? "" : search.trim().toLowerCase(Locale.ROOT);
        String durationFilter = (duration == null) ? "" : duration.trim();

        Comparator<Course> comparator = resolveComparator(sortBy);

        return courses.stream()
                .filter(c -> !onlyAvailable || c.getAvailableSeats() > 0)
                .filter(c -> durationFilter.isEmpty() || c.getDuration().equalsIgnoreCase(durationFilter))
                .filter(c -> query.isEmpty()
                        || c.getName().toLowerCase(Locale.ROOT).contains(query)
                        || c.getInstructor().toLowerCase(Locale.ROOT).contains(query))
                .sorted(comparator)
                .collect(Collectors.toList());
    }

    /**
     * Extracts sorted distinct durations from the course catalog via Stream API.
     */
    public List<String> extractDistinctDurations(List<Course> courses) {
        return courses.stream()
                .map(Course::getDuration)
                .distinct()
                .sorted(Comparator.comparingInt(this::extractLeadingNumber)
                        .thenComparing(String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Generates a course-wise registration report using Collections ({@link Map}) and Stream API,
     * sorted by registered student count descending, then course name ascending.
     */
    public List<CourseReport> buildCourseWiseReport(List<Course> courses, List<Registration> registrations) {
        Map<Integer, List<Registration>> groupedByCourse = registrations.stream()
                .collect(Collectors.groupingBy(Registration::getCourseId));

        return courses.stream()
                .map(course -> new CourseReport(
                        course,
                        groupedByCourse.getOrDefault(course.getId(), Collections.emptyList())))
                .sorted(Comparator.comparingInt(CourseReport::getRegisteredCount).reversed()
                        .thenComparing(r -> r.getCourse().getName(), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * Groups all registrations by student ID so the Admin dashboard can display each student
     * alongside every course they have enrolled in.
     */
    public Map<Integer, List<Registration>> groupRegistrationsByStudent(
            List<Student> students, List<Registration> registrations) {

        Map<Integer, List<Registration>> byStudentId = registrations.stream()
                .collect(Collectors.groupingBy(Registration::getStudentId));

        Map<Integer, List<Registration>> ordered = new LinkedHashMap<>();
        students.stream()
                .sorted(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(s -> ordered.put(s.getId(), byStudentId.getOrDefault(s.getId(), Collections.emptyList())));
        return ordered;
    }

    /**
     * Computes summary statistics across courses using Stream reductions.
     */
    public int calculateTotalSeats(List<Course> courses) {
        return courses.stream().mapToInt(Course::getTotalSeats).sum();
    }

    public int calculateTotalAvailableSeats(List<Course> courses) {
        return courses.stream().mapToInt(Course::getAvailableSeats).sum();
    }

    private Comparator<Course> resolveComparator(String sortBy) {
        if (sortBy == null) {
            return Comparator.comparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
        }
        return switch (sortBy) {
            case "seats_desc" -> Comparator.comparingInt(Course::getAvailableSeats).reversed()
                    .thenComparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
            case "seats_asc" -> Comparator.comparingInt(Course::getAvailableSeats)
                    .thenComparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
            case "duration" -> Comparator.comparingInt((Course c) -> extractLeadingNumber(c.getDuration()))
                    .thenComparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
            case "instructor" -> Comparator.comparing(Course::getInstructor, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
            default -> Comparator.comparing(Course::getName, String.CASE_INSENSITIVE_ORDER);
        };
    }

    private int extractLeadingNumber(String text) {
        if (text == null) {
            return Integer.MAX_VALUE;
        }
        String digits = text.replaceAll("[^0-9].*$", "").trim();
        if (digits.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }
}
