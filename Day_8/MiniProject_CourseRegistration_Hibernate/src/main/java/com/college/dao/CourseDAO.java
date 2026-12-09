package com.college.dao;

import com.college.model.Course;
import com.college.util.DataAccessException;
import com.college.util.HibernateUtil;
import com.college.util.RegistrationException;
import jakarta.persistence.LockModeType;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Hibernate-based DAO for {@link Course} featuring:
 * <ul>
 *   <li>Zero manual SQL — pure Hibernate Session, HQL, and Criteria API</li>
 *   <li>HQL query for courses with {@code availableSeats > 0}</li>
 *   <li>HQL and Criteria API pagination</li>
 *   <li>Second-level cache support via {@code @Cacheable} and query caching</li>
 *   <li>Transactional seat safety using {@link LockModeType#PESSIMISTIC_WRITE}</li>
 * </ul>
 */
public class CourseDAO implements GenericDAO<Course, Integer> {

    @Override
    public Optional<Course> findById(Integer id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return Optional.ofNullable(session.get(Course.class, id));
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch course id=" + id, e);
        }
    }

    @Override
    public List<Course> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Course c ORDER BY c.id ASC", Course.class)
                    .setCacheable(true)
                    .list();
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch courses", e);
        }
    }

    /**
     * Required Day 8 HQL Query #1: Fetch all courses with {@code availableSeats > 0}.
     */
    public List<Course> findAvailableCourses() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Query<Course> q = session.createQuery(
                    "FROM Course c WHERE c.availableSeats > :seats ORDER BY c.id ASC", Course.class);
            q.setParameter("seats", 0);
            q.setCacheable(true);
            return q.list();
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch available courses via HQL", e);
        }
    }

    /**
     * Optional Enhancement: Paginated course catalog using HQL ({@code setFirstResult} / {@code setMaxResults}).
     *
     * @param page          1-based page number
     * @param pageSize      number of courses per page
     * @param onlyAvailable if true, filters {@code availableSeats > 0}
     */
    public List<Course> findCoursesPaginatedHql(int page, int pageSize, boolean onlyAvailable) {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, pageSize);
        String hql = onlyAvailable
                ? "FROM Course c WHERE c.availableSeats > 0 ORDER BY c.name ASC"
                : "FROM Course c ORDER BY c.name ASC";

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(hql, Course.class)
                    .setFirstResult((safePage - 1) * safeSize)
                    .setMaxResults(safeSize)
                    .list();
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch paginated courses via HQL", e);
        }
    }

    /**
     * Optional Enhancement: Dynamic filtering, sorting, and pagination using the JPA Criteria API.
     */
    public List<Course> findCoursesPaginatedCriteria(
            String search,
            String duration,
            boolean onlyAvailable,
            String sortBy,
            int page,
            int pageSize) {

        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, pageSize);

        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Course> cq = cb.createQuery(Course.class);
            Root<Course> root = cq.from(Course.class);

            List<Predicate> predicates = buildCriteriaPredicates(cb, root, search, duration, onlyAvailable);
            if (!predicates.isEmpty()) {
                cq.where(predicates.toArray(new Predicate[0]));
            }
            cq.orderBy(resolveCriteriaOrder(cb, root, sortBy));

            return session.createQuery(cq)
                    .setFirstResult((safePage - 1) * safeSize)
                    .setMaxResults(safeSize)
                    .getResultList();
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch paginated courses via Criteria API", e);
        }
    }

    /**
     * Returns the total matching course count for Criteria API pagination metadata.
     */
    public long countCoursesCriteria(String search, String duration, boolean onlyAvailable) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
            Root<Course> root = countQuery.from(Course.class);
            countQuery.select(cb.count(root));

            List<Predicate> predicates = buildCriteriaPredicates(cb, root, search, duration, onlyAvailable);
            if (!predicates.isEmpty()) {
                countQuery.where(predicates.toArray(new Predicate[0]));
            }
            Long result = session.createQuery(countQuery).uniqueResult();
            return (result == null) ? 0L : result;
        } catch (Exception e) {
            throw new DataAccessException("Failed to count courses via Criteria API", e);
        }
    }

    /**
     * Loads all courses into a {@link Map} keyed by course ID for O(1) lookup.
     */
    public Map<Integer, Course> findAllAsMap() {
        Map<Integer, Course> courseMap = new LinkedHashMap<>();
        for (Course course : findAll()) {
            courseMap.put(course.getId(), course);
        }
        return courseMap;
    }

    @Override
    public int save(Course course) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.persist(course);
            tx.commit();
            return course.getId();
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to create course: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Course course) {
        try {
            return updateCourseSafely(course);
        } catch (RegistrationException e) {
            throw new DataAccessException(e.getMessage(), e);
        }
    }

    /**
     * Transactionally updates a course using Hibernate pessimistic locking while ensuring
     * {@code totalSeats} is never reduced below currently enrolled students.
     */
    public boolean updateCourseSafely(Course course) throws RegistrationException {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            Course managed = session.find(Course.class, course.getId(), LockModeType.PESSIMISTIC_WRITE);
            if (managed == null) {
                tx.rollback();
                throw new RegistrationException("Course no longer exists.");
            }

            Long enrolled = session.createQuery(
                            "SELECT COUNT(r.id) FROM Registration r WHERE r.course.id = :courseId", Long.class)
                    .setParameter("courseId", course.getId())
                    .uniqueResult();
            int enrolledCount = (enrolled == null) ? 0 : enrolled.intValue();

            if (course.getTotalSeats() < enrolledCount) {
                tx.rollback();
                throw new RegistrationException(
                        "Total seats (" + course.getTotalSeats()
                                + ") cannot be less than currently enrolled students (" + enrolledCount + ").");
            }

            int recalculatedAvailable = course.getTotalSeats() - enrolledCount;
            managed.setName(course.getName());
            managed.setInstructor(course.getInstructor());
            managed.setDuration(course.getDuration());
            managed.setTotalSeats(course.getTotalSeats());
            managed.setAvailableSeats(recalculatedAvailable);

            tx.commit();
            course.setAvailableSeats(recalculatedAvailable);
            return true;
        } catch (RegistrationException e) {
            rollbackQuietly(tx);
            throw e;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to update course id=" + course.getId(), e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            Course managed = session.get(Course.class, id);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            session.remove(managed);
            tx.commit();
            return true;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to delete course id=" + id, e);
        }
    }

    private List<Predicate> buildCriteriaPredicates(
            CriteriaBuilder cb,
            Root<Course> root,
            String search,
            String duration,
            boolean onlyAvailable) {

        List<Predicate> predicates = new ArrayList<>();
        if (onlyAvailable) {
            predicates.add(cb.greaterThan(root.get("availableSeats"), 0));
        }
        if (duration != null && !duration.isBlank()) {
            predicates.add(cb.equal(cb.lower(root.get("duration")), duration.trim().toLowerCase(Locale.ROOT)));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("instructor")), pattern)));
        }
        return predicates;
    }

    private List<Order> resolveCriteriaOrder(CriteriaBuilder cb, Root<Course> root, String sortBy) {
        if (sortBy == null) {
            return List.of(cb.asc(root.get("name")));
        }
        return switch (sortBy) {
            case "seats_desc" -> List.of(cb.desc(root.get("availableSeats")), cb.asc(root.get("name")));
            case "seats_asc" -> List.of(cb.asc(root.get("availableSeats")), cb.asc(root.get("name")));
            case "instructor" -> List.of(cb.asc(root.get("instructor")), cb.asc(root.get("name")));
            case "duration" -> List.of(cb.asc(root.get("duration")), cb.asc(root.get("name")));
            default -> List.of(cb.asc(root.get("name")));
        };
    }

    private void rollbackQuietly(Transaction tx) {
        if (tx != null && tx.isActive()) {
            try {
                tx.rollback();
            } catch (Exception ignored) {
                // Preserve original exception
            }
        }
    }
}
