package com.msmepulse.service;

import com.msmepulse.dao.BusinessDAO;
import com.msmepulse.dao.MessageDAO;
import com.msmepulse.dao.UserDAO;
import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.Business;
import com.msmepulse.model.BusinessThreadSummary;
import com.msmepulse.model.Message;
import com.msmepulse.model.User;
import com.msmepulse.util.ValidationUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MessageService {
    private final MessageDAO messageDAO = new MessageDAO();
    private final BusinessDAO businessDAO = new BusinessDAO();
    private final UserDAO userDAO = new UserDAO();
    private final SmtpMailService smtpMailService = new SmtpMailService();
    private final ImapReplySyncService imapReplySyncService = new ImapReplySyncService();

    public User getPrimaryAdmin() {
        return userDAO.findPrimaryAdmin();
    }

    public SmtpMailService.SmtpConfig getSmtpConfig() {
        return smtpMailService.loadConfig();
    }

    public ImapReplySyncService.SyncResult syncEmailReplies(boolean force) {
        return imapReplySyncService.syncReplies(force);
    }

    public List<Message> listForOwnerAndMarkRead(long businessId) {
        messageDAO.markReadByBusinessAndSenderRole(businessId, "ADMIN");
        return messageDAO.listByBusiness(businessId);
    }

    public int countUnreadForOwner(long businessId) {
        return messageDAO.countUnreadForOwner(businessId);
    }

    public List<Message> listForAdmin(Long businessIdFilter) {
        if (businessIdFilter != null) {
            messageDAO.markReadByBusinessAndSenderRole(businessIdFilter, "OWNER");
        }
        return messageDAO.listAll(businessIdFilter);
    }

    public List<BusinessThreadSummary> listThreadSummaries() {
        return messageDAO.listThreadSummaries();
    }

    public int countTotalUnreadForAdmin() {
        return messageDAO.countTotalUnreadForAdmin();
    }

    public Message sendOwnerToAdmin(long businessId, long ownerUserId, String subject, String body) {
        String cleanSubject = SmtpMailService.sanitizeHeader(subject);
        String cleanBody = ValidationUtil.trimToEmpty(body);
        validateMessageFields(cleanSubject, cleanBody);

        Business business = businessDAO.findById(businessId);
        User owner = userDAO.findByIdAndBusiness(ownerUserId, businessId);
        User admin = userDAO.findPrimaryAdmin();

        if (business == null || owner == null) {
            throw new ResourceNotFoundException("Your business account could not be verified.");
        }
        if (admin == null || ValidationUtil.isBlank(admin.getEmail())) {
            throw new ResourceNotFoundException("Platform administrator contact is not configured.");
        }

        String formattedBody = """
                New message from MSME Pulse Business Owner:

                Business: %s (ID #%d)
                Owner: %s <%s>
                Phone: %s
                ------------------------------------------------------------

                %s

                ------------------------------------------------------------
                Reply directly to this email or respond from the MSME Pulse Admin Messages console.
                """.formatted(
                business.getName(),
                business.getId(),
                owner.getFullName(),
                owner.getEmail(),
                ValidationUtil.isBlank(business.getPhone()) ? "N/A" : business.getPhone(),
                cleanBody
        );

        String emailSubject = "[MSME Pulse #B" + businessId + " - " + business.getName() + "] " + cleanSubject;
        SmtpMailService.DeliveryResult result = smtpMailService.sendEmail(
                admin.getEmail(),
                owner.getEmail(),
                owner.getFullName(),
                emailSubject,
                formattedBody
        );

        Message msg = new Message();
        msg.setBusinessId(businessId);
        msg.setSenderUserId(ownerUserId);
        msg.setSenderRole("OWNER");
        msg.setRecipientEmail(admin.getEmail());
        msg.setSubject(cleanSubject);
        msg.setBody(cleanBody);
        msg.setEmailStatus(result.getStatus());
        msg.setEmailError(result.getDetail());
        msg.setInternetMessageId(result.getInternetMessageId());
        msg.setRead(false);

        long id = messageDAO.insert(msg);
        return messageDAO.findById(id);
    }

    public Message sendAdminToOwner(long adminUserId, long targetBusinessId, String subject, String body) {
        String cleanSubject = SmtpMailService.sanitizeHeader(subject);
        String cleanBody = ValidationUtil.trimToEmpty(body);
        validateMessageFields(cleanSubject, cleanBody);

        Business business = businessDAO.findById(targetBusinessId);
        if (business == null) {
            throw new ResourceNotFoundException("Selected business account was not found.");
        }
        User owner = userDAO.findPrimaryOwnerByBusiness(targetBusinessId);
        if (owner == null) {
            throw new ResourceNotFoundException("Selected business has no registered owner account.");
        }
        User admin = userDAO.findPrimaryAdmin();
        String adminName = admin != null ? admin.getFullName() : "MSME Pulse Admin";
        String adminEmail = admin != null ? admin.getEmail() : "";

        String recipientEmail = ValidationUtil.isBlank(owner.getEmail()) ? business.getEmail() : owner.getEmail();
        if (ValidationUtil.isBlank(recipientEmail)) {
            throw new ValidationException("The selected business does not have a valid email address.");
        }

        String formattedBody = """
                Hello %s,

                You have received a message from %s (MSME Pulse Platform Administrator) regarding %s:

                ------------------------------------------------------------

                %s

                ------------------------------------------------------------
                You can reply directly to this email or via Messages inside MSME Pulse.
                """.formatted(
                owner.getFullName(),
                adminName,
                business.getName(),
                cleanBody
        );

        String emailSubject = "[MSME Pulse Admin #B" + targetBusinessId + "] " + cleanSubject;
        SmtpMailService.DeliveryResult result = smtpMailService.sendEmail(
                recipientEmail,
                adminEmail,
                adminName,
                emailSubject,
                formattedBody
        );

        Message msg = new Message();
        msg.setBusinessId(targetBusinessId);
        msg.setSenderUserId(adminUserId);
        msg.setSenderRole("ADMIN");
        msg.setRecipientEmail(recipientEmail);
        msg.setSubject(cleanSubject);
        msg.setBody(cleanBody);
        msg.setEmailStatus(result.getStatus());
        msg.setEmailError(result.getDetail());
        msg.setInternetMessageId(result.getInternetMessageId());
        msg.setRead(false);

        long id = messageDAO.insert(msg);
        return messageDAO.findById(id);
    }

    public SmtpMailService.DeliveryResult sendAccountStatusNotification(long adminUserId, long businessId, String newStatus) {
        Business business = businessDAO.findById(businessId);
        User owner = userDAO.findPrimaryOwnerByBusiness(businessId);
        if (business == null || owner == null) {
            return SmtpMailService.DeliveryResult.failed("Business or owner record not found.");
        }
        long resolvedAdminId = adminUserId;
        User admin = userDAO.findPrimaryAdmin();
        if (resolvedAdminId <= 0 && admin != null) {
            resolvedAdminId = admin.getId();
        }
        if (resolvedAdminId <= 0) {
            return SmtpMailService.DeliveryResult.failed("No active platform administrator found.");
        }

        String subject;
        String body;
        if ("SUSPENDED".equalsIgnoreCase(newStatus)) {
            subject = "Account Suspended — " + business.getName();
            body = "Your MSME Pulse business account (" + business.getName()
                    + ") has been temporarily suspended by the platform administrator. "
                    + "Please reply to this email if you believe this was in error or need assistance reactivating your account.";
        } else if ("ACTIVE".equalsIgnoreCase(newStatus)) {
            subject = "Account Activated — " + business.getName();
            body = "Good news! Your MSME Pulse business account (" + business.getName()
                    + ") is now ACTIVE. You can sign in and resume normal operations immediately.";
        } else {
            subject = "Account Status Updated (" + newStatus + ") — " + business.getName();
            body = "Your MSME Pulse business account (" + business.getName()
                    + ") status has been updated to " + newStatus + " by the platform administrator.";
        }

        Message saved = sendAdminToOwner(resolvedAdminId, businessId, subject, body);
        return new SmtpMailService.DeliveryResult(saved.getEmailStatus(), saved.getEmailError());
    }

    public Message resendEmailForOwner(long businessId, long messageId) {
        Message msg = messageDAO.findByIdAndBusiness(messageId, businessId);
        if (msg == null || !"OWNER".equalsIgnoreCase(msg.getSenderRole())) {
            throw new ResourceNotFoundException("Message not found.");
        }
        return retryDelivery(msg);
    }

    public Message resendEmailForAdmin(long messageId) {
        Message msg = messageDAO.findById(messageId);
        if (msg == null) {
            throw new ResourceNotFoundException("Message not found.");
        }
        return retryDelivery(msg);
    }

    public SmtpMailService.DeliveryResult sendTestEmail(long adminUserId) {
        User admin = userDAO.findPrimaryAdmin();
        if (admin == null || ValidationUtil.isBlank(admin.getEmail())) {
            throw new ResourceNotFoundException("Platform administrator email not found.");
        }
        SmtpMailService.SmtpConfig cfg = smtpMailService.loadConfig();
        String body = """
                Hello %s,

                This is a test email from MSME Pulse confirming that your SMTP service is configured and working properly.

                SMTP Host: %s:%d
                STARTTLS: %s
                From: %s
                """.formatted(
                admin.getFullName(),
                cfg.getHost(),
                cfg.getPort(),
                cfg.isStarttls() ? "Enabled" : "Disabled",
                cfg.getFromEmail()
        );
        return smtpMailService.sendEmail(
                admin.getEmail(),
                admin.getEmail(),
                admin.getFullName(),
                "[MSME Pulse] SMTP Configuration Test Successful",
                body
        );
    }

    private Message retryDelivery(Message msg) {
        String emailSubject = "OWNER".equalsIgnoreCase(msg.getSenderRole())
                ? "[MSME Pulse #B" + msg.getBusinessId() + " - " + msg.getBusinessName() + "] " + msg.getSubject()
                : "[MSME Pulse Admin #B" + msg.getBusinessId() + "] " + msg.getSubject();

        SmtpMailService.DeliveryResult result = smtpMailService.sendEmail(
                msg.getRecipientEmail(),
                msg.getSenderEmail(),
                msg.getSenderName(),
                emailSubject,
                msg.getBody()
        );
        messageDAO.updateEmailDelivery(msg.getId(), result.getStatus(), result.getDetail(), result.getInternetMessageId());
        return messageDAO.findById(msg.getId());
    }

    private void validateMessageFields(String subject, String body) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ValidationUtil.isBlank(subject)) {
            errors.put("subject", "Subject is required.");
        } else if (subject.length() > 160) {
            errors.put("subject", "Subject must be 160 characters or fewer.");
        }

        if (ValidationUtil.isBlank(body)) {
            errors.put("body", "Message body is required.");
        } else if (body.length() > 4000) {
            errors.put("body", "Message body must be 4,000 characters or fewer.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException("Please complete all required message fields.", errors);
        }
    }
}
