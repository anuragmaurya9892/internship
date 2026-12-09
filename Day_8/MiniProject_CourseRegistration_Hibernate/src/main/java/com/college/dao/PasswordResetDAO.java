package com.college.dao;

import com.college.model.PasswordResetToken;
import com.college.model.Student;
import com.college.util.DataAccessException;
import com.college.util.HibernateUtil;
import com.college.util.RegistrationException;
import jakarta.persistence.LockModeType;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Hibernate-based DAO for {@link PasswordResetToken} replacing raw JDBC in password reset flows.
 */
public class PasswordResetDAO {

    public void createToken(int studentId, String tokenHash, int expiryMinutes) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            // Invalidate any previous unused tokens for this student
            session.createMutationQuery(
                            "UPDATE PasswordResetToken t SET t.used = true "
                                    + "WHERE t.student.id = :studentId AND t.used = false")
                    .setParameter("studentId", studentId)
                    .executeUpdate();

            Student student = session.getReference(Student.class, studentId);
            Timestamp expiresAt = Timestamp.from(Instant.now().plus(expiryMinutes, ChronoUnit.MINUTES));
            PasswordResetToken token = new PasswordResetToken(student, tokenHash, expiresAt);
            session.persist(token);

            tx.commit();
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Failed to create password reset token", e);
        }
    }

    public Optional<String> findValidTokenEmail(String tokenHash) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String email = session.createQuery(
                            "SELECT t.student.email FROM PasswordResetToken t "
                                    + "WHERE t.tokenHash = :hash AND t.used = false AND t.expiresAt > :now",
                            String.class)
                    .setParameter("hash", tokenHash)
                    .setParameter("now", Timestamp.from(Instant.now()))
                    .uniqueResult();
            return Optional.ofNullable(email);
        } catch (Exception e) {
            throw new DataAccessException("Failed to validate password reset token", e);
        }
    }

    public void resetPasswordWithToken(String tokenHash, String newPasswordHash) throws RegistrationException {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();

            PasswordResetToken token = session.createQuery(
                            "FROM PasswordResetToken t JOIN FETCH t.student WHERE t.tokenHash = :hash",
                            PasswordResetToken.class)
                    .setParameter("hash", tokenHash)
                    .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                    .uniqueResult();

            if (token == null) {
                tx.rollback();
                throw new RegistrationException(
                        "This password reset link is invalid. Please request a new reset link.");
            }

            Timestamp now = Timestamp.from(Instant.now());
            if (token.isUsed() || !token.getExpiresAt().after(now)) {
                tx.rollback();
                throw new RegistrationException(
                        "This password reset link has expired or has already been used. Please request a new one.");
            }

            Student student = token.getStudent();
            student.setPassword(newPasswordHash);

            session.createMutationQuery(
                            "UPDATE PasswordResetToken t SET t.used = true "
                                    + "WHERE t.student.id = :studentId AND t.used = false")
                    .setParameter("studentId", student.getId())
                    .executeUpdate();

            tx.commit();
        } catch (RegistrationException e) {
            rollbackQuietly(tx);
            throw e;
        } catch (Exception e) {
            rollbackQuietly(tx);
            throw new DataAccessException("Transaction failed while resetting password", e);
        }
    }

    public void deleteByTokenHash(String tokenHash) {
        Transaction tx = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            tx = session.beginTransaction();
            session.createMutationQuery("DELETE FROM PasswordResetToken t WHERE t.tokenHash = :hash")
                    .setParameter("hash", tokenHash)
                    .executeUpdate();
            tx.commit();
        } catch (Exception ignored) {
            rollbackQuietly(tx);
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
