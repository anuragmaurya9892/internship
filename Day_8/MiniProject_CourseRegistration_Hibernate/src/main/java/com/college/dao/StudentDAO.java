package com.college.dao;

import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.HibernateUtil;
import com.college.util.PasswordUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Hibernate-based DAO for {@link Student} (zero raw JDBC/SQL).
 */
public class StudentDAO implements GenericDAO<Student, Integer> {

    @Override
    public Optional<Student> findById(Integer id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return Optional.ofNullable(session.get(Student.class, id));
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch student by id=" + id, e);
        }
    }

    public Optional<Student> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Student student = session.createQuery(
                            "FROM Student s WHERE LOWER(s.email) = LOWER(:email)", Student.class)
                    .setParameter("email", email.trim())
                    .setCacheable(true)
                    .uniqueResult();
            return Optional.ofNullable(student);
        } catch (Exception e) {
            throw new DataAccessException("Failed to fetch student by email", e);
        }
    }

    public boolean emailExists(String email) {
        if (email == null) {
            return false;
        }
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                            "SELECT COUNT(s.id) FROM Student s WHERE LOWER(s.email) = LOWER(:email)", Long.class)
                    .setParameter("email", email.trim())
                    .uniqueResult();
            return count != null && count > 0;
        } catch (Exception e) {
            throw new DataAccessException("Failed to check email existence", e);
        }
    }

    /**
     * Authenticates a user by email and raw password against the salted SHA-256 hash stored in DB.
     */
    public Optional<Student> authenticate(String email, String rawPassword) {
        Optional<Student> candidate = findByEmail(email);
        if (candidate.isPresent() && PasswordUtil.verifyPassword(rawPassword, candidate.get().getPassword())) {
            return Optional.of(candidate.get().copyWithoutPassword());
        }
        return Optional.empty();
    }

    @Override
    public List<Student> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("FROM Student s ORDER BY s.name ASC", Student.class)
                    .list()
                    .stream()
                    .map(Student::copyWithoutPassword)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new DataAccessException("Failed to list all students", e);
        }
    }

    /**
     * Returns only users with role STUDENT (excluding ADMIN accounts) for admin reports.
     */
    public List<Student> findAllStudentsOnly() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery(
                            "FROM Student s WHERE s.role = :role ORDER BY s.name ASC", Student.class)
                    .setParameter("role", Student.ROLE_STUDENT)
                    .list()
                    .stream()
                    .map(Student::copyWithoutPassword)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            throw new DataAccessException("Failed to list registered students", e);
        }
    }

    @Override
    public int save(Student student) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            if (student.getEmail() != null) {
                student.setEmail(student.getEmail().toLowerCase());
            }
            if (student.getRole() == null || student.getRole().isBlank()) {
                student.setRole(Student.ROLE_STUDENT);
            }
            session.persist(student);
            tx.commit();
            return student.getId();
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to register student: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean update(Student student) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            Student managed = session.get(Student.class, student.getId());
            if (managed == null) {
                tx.rollback();
                return false;
            }
            managed.setName(student.getName());
            managed.setMobile(student.getMobile());
            tx.commit();
            return true;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to update student id=" + student.getId(), e);
        }
    }

    @Override
    public boolean delete(Integer id) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            Student managed = session.get(Student.class, id);
            if (managed == null) {
                tx.rollback();
                return false;
            }
            session.remove(managed);
            tx.commit();
            return true;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to delete student id=" + id, e);
        }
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
