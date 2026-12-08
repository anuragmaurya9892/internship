package com.msmepulse.service;

import com.msmepulse.dao.BusinessDAO;
import com.msmepulse.dao.UserDAO;
import com.msmepulse.exception.AppException;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Business;
import com.msmepulse.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class AdminService {
    private static final Set<String> ALLOWED_STATUSES = Set.of("ACTIVE", "SUSPENDED", "INACTIVE");

    private final BusinessDAO businessDAO = new BusinessDAO();
    private final UserDAO userDAO = new UserDAO();
    private final MessageService messageService = new MessageService();

    public List<Business> listBusinesses(String search, String statusFilter) {
        return businessDAO.listAllWithSummary(search, statusFilter);
    }

    public void updateBusinessStatus(long businessId, String newStatus) {
        updateBusinessStatus(0L, businessId, newStatus);
    }

    public SmtpMailService.DeliveryResult updateBusinessStatus(long adminUserId, long businessId, String newStatus) {
        String cleanStatus = newStatus == null ? "" : newStatus.trim().toUpperCase();
        if (!ALLOWED_STATUSES.contains(cleanStatus)) {
            throw new ValidationException("Invalid status value. Allowed: ACTIVE, SUSPENDED, INACTIVE.");
        }

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            boolean updated = businessDAO.updateStatus(conn, businessId, cleanStatus);
            if (!updated) {
                throw new ResourceNotFoundException("Business account not found.");
            }
            userDAO.updateStatusByBusiness(conn, businessId, cleanStatus);
            conn.commit();
        } catch (ResourceNotFoundException e) {
            DBConnection.rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(conn);
            throw new AppException("Unable to update business account status.", e);
        } finally {
            DBConnection.restoreAutoCommitAndClose(conn);
        }

        // Dispatch notification email + audit message outside DB transaction so SMTP never holds locks
        return messageService.sendAccountStatusNotification(adminUserId, businessId, cleanStatus);
    }
}
