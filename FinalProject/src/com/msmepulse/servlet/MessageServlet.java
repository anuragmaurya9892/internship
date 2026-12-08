package com.msmepulse.servlet;

import com.msmepulse.exception.ResourceNotFoundException;
import com.msmepulse.exception.ValidationException;
import com.msmepulse.model.BusinessThreadSummary;
import com.msmepulse.model.Message;
import com.msmepulse.service.ImapReplySyncService;
import com.msmepulse.service.MessageService;
import com.msmepulse.service.SmtpMailService;
import com.msmepulse.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

public class MessageServlet extends BaseServlet {
    private static final long serialVersionUID = 1L;
    private final transient MessageService messageService = new MessageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        boolean isAdminRoute = req.getServletPath().startsWith("/admin");
        if (isAdminRoute) {
            handleAdminGet(req, resp);
        } else {
            handleOwnerGet(req, resp);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        boolean isAdminRoute = req.getServletPath().startsWith("/admin");
        String pathInfo = req.getPathInfo();

        if (isAdminRoute) {
            if ("/send".equals(pathInfo)) {
                handleAdminSend(req, resp);
            } else if ("/resend".equals(pathInfo)) {
                handleAdminResend(req, resp);
            } else if ("/sync".equals(pathInfo)) {
                handleAdminSync(req, resp);
            } else if ("/test-smtp".equals(pathInfo)) {
                handleAdminTestSmtp(req, resp);
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } else {
            if ("/send".equals(pathInfo)) {
                handleOwnerSend(req, resp);
            } else if ("/resend".equals(pathInfo)) {
                handleOwnerResend(req, resp);
            } else if ("/sync".equals(pathInfo)) {
                handleOwnerSync(req, resp);
            } else {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        }
    }

    private void handleOwnerGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        messageService.syncEmailReplies(false);
        long businessId = getBusinessId(req);
        List<Message> messages = messageService.listForOwnerAndMarkRead(businessId);
        req.setAttribute("activeNav", "messages");
        req.setAttribute("adminContact", messageService.getPrimaryAdmin());
        req.setAttribute("smtpConfig", messageService.getSmtpConfig());
        req.setAttribute("messages", messages);
        req.setAttribute("prefillSubject", ValidationUtil.trimToEmpty(req.getParameter("subject")));
        forward(req, resp, "messages/owner.jsp");
    }

    private void handleOwnerSend(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long businessId = getBusinessId(req);
        long userId = getUserId(req);
        String subject = req.getParameter("subject");
        String body = req.getParameter("body");

        try {
            Message saved = messageService.sendOwnerToAdmin(businessId, userId, subject, body);
            setDeliveryFlash(req, saved, "Message sent to Platform Admin");
            redirect(req, resp, "/messages");
        } catch (ValidationException e) {
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            req.setAttribute("prefillSubject", ValidationUtil.trimToEmpty(subject));
            req.setAttribute("prefillBody", ValidationUtil.trimToEmpty(body));
            req.setAttribute("activeNav", "messages");
            req.setAttribute("adminContact", messageService.getPrimaryAdmin());
            req.setAttribute("smtpConfig", messageService.getSmtpConfig());
            req.setAttribute("messages", messageService.listForOwnerAndMarkRead(businessId));
            forward(req, resp, "messages/owner.jsp");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
            redirect(req, resp, "/messages");
        }
    }

    private void handleOwnerResend(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        long businessId = getBusinessId(req);
        Long messageId = ValidationUtil.parseLong(req.getParameter("messageId"));
        if (messageId == null) {
            setFlashError(req, "Invalid message selected.");
            redirect(req, resp, "/messages");
            return;
        }
        try {
            Message updated = messageService.resendEmailForOwner(businessId, messageId);
            setDeliveryFlash(req, updated, "Email retry completed");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
        }
        redirect(req, resp, "/messages");
    }

    private void handleOwnerSync(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        ImapReplySyncService.SyncResult result = messageService.syncEmailReplies(true);
        if (!result.isAttempted()) {
            setFlashError(req, "Inbound Gmail reply sync (IMAP) is not enabled in config/mail.properties.");
        } else if (result.getError() != null) {
            setFlashError(req, "Unable to sync Gmail replies: " + result.getError());
        } else if (result.getImportedCount() > 0) {
            setFlashSuccess(req, "Synced " + result.getImportedCount() + " new email reply(ies) from Gmail.");
        } else {
            setFlashSuccess(req, "Inbox is up to date — no new Gmail replies found.");
        }
        redirect(req, resp, "/messages");
    }

    private void handleAdminGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        messageService.syncEmailReplies(false);
        Long selectedBusinessId = ValidationUtil.parseLong(req.getParameter("businessId"));
        List<Message> messages = messageService.listForAdmin(selectedBusinessId);
        List<BusinessThreadSummary> threads = messageService.listThreadSummaries();
        int totalUnread = messageService.countTotalUnreadForAdmin();

        req.setAttribute("activeNav", "admin-messages");
        req.setAttribute("threads", threads);
        req.setAttribute("messages", messages);
        req.setAttribute("selectedBusinessId", selectedBusinessId);
        req.setAttribute("totalUnread", totalUnread);
        req.setAttribute("smtpConfig", messageService.getSmtpConfig());
        req.setAttribute("adminContact", messageService.getPrimaryAdmin());
        req.setAttribute("prefillSubject", ValidationUtil.trimToEmpty(req.getParameter("subject")));
        forward(req, resp, "admin/messages.jsp");
    }

    private void handleAdminSend(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        long adminUserId = getUserId(req);
        Long targetBusinessId = ValidationUtil.parseLong(req.getParameter("businessId"));
        String subject = req.getParameter("subject");
        String body = req.getParameter("body");

        if (targetBusinessId == null) {
            setFlashError(req, "Please select a registered business to message.");
            redirect(req, resp, "/admin/messages");
            return;
        }

        try {
            Message saved = messageService.sendAdminToOwner(adminUserId, targetBusinessId, subject, body);
            setDeliveryFlash(req, saved, "Message sent to " + saved.getBusinessName());
            redirect(req, resp, "/admin/messages?businessId=" + targetBusinessId);
        } catch (ValidationException e) {
            req.setAttribute("errorMessage", e.getMessage());
            req.setAttribute("fieldErrors", e.getFieldErrors());
            req.setAttribute("selectedBusinessId", targetBusinessId);
            req.setAttribute("prefillSubject", ValidationUtil.trimToEmpty(subject));
            req.setAttribute("prefillBody", ValidationUtil.trimToEmpty(body));
            req.setAttribute("activeNav", "admin-messages");
            req.setAttribute("threads", messageService.listThreadSummaries());
            req.setAttribute("messages", messageService.listForAdmin(targetBusinessId));
            req.setAttribute("totalUnread", messageService.countTotalUnreadForAdmin());
            req.setAttribute("smtpConfig", messageService.getSmtpConfig());
            req.setAttribute("adminContact", messageService.getPrimaryAdmin());
            forward(req, resp, "admin/messages.jsp");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
            redirect(req, resp, "/admin/messages");
        }
    }

    private void handleAdminResend(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        Long messageId = ValidationUtil.parseLong(req.getParameter("messageId"));
        Long businessId = ValidationUtil.parseLong(req.getParameter("businessId"));
        if (messageId == null) {
            setFlashError(req, "Invalid message selected.");
            redirect(req, resp, "/admin/messages");
            return;
        }
        try {
            Message updated = messageService.resendEmailForAdmin(messageId);
            setDeliveryFlash(req, updated, "Email retry completed");
        } catch (ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
        }
        String suffix = businessId != null ? "?businessId=" + businessId : "";
        redirect(req, resp, "/admin/messages" + suffix);
    }

    private void handleAdminSync(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        Long businessId = ValidationUtil.parseLong(req.getParameter("businessId"));
        ImapReplySyncService.SyncResult result = messageService.syncEmailReplies(true);
        if (!result.isAttempted()) {
            setFlashError(req, "Inbound Gmail reply sync (IMAP) is not enabled in config/mail.properties.");
        } else if (result.getError() != null) {
            setFlashError(req, "Unable to sync Gmail replies: " + result.getError());
        } else if (result.getImportedCount() > 0) {
            setFlashSuccess(req, "Synced " + result.getImportedCount() + " new email reply(ies) from Gmail.");
        } else {
            setFlashSuccess(req, "All threads are up to date — no new Gmail replies found.");
        }
        String suffix = businessId != null ? "?businessId=" + businessId : "";
        redirect(req, resp, "/admin/messages" + suffix);
    }

    private void handleAdminTestSmtp(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        try {
            SmtpMailService.DeliveryResult result = messageService.sendTestEmail(getUserId(req));
            if (result.isSent()) {
                setFlashSuccess(req, "SMTP test email sent successfully! Check your admin inbox.");
            } else {
                setFlashError(req, "SMTP test email not sent (" + result.getStatus() + "): "
                        + (result.getDetail() != null ? result.getDetail() : "Check config/mail.properties."));
            }
        } catch (ResourceNotFoundException e) {
            setFlashError(req, e.getMessage());
        }
        redirect(req, resp, "/admin/messages");
    }

    private void setDeliveryFlash(HttpServletRequest req, Message msg, String prefix) {
        if (Message.STATUS_SENT.equals(msg.getEmailStatus())) {
            setFlashSuccess(req, prefix + " and emailed to " + msg.getRecipientEmail() + ".");
        } else if (Message.STATUS_DISABLED.equals(msg.getEmailStatus())) {
            setFlashSuccess(req, prefix + " (saved in app). SMTP email is currently disabled — configure config/mail.properties to send live emails.");
        } else {
            setFlashError(req, prefix + " (saved in app), but SMTP delivery failed: "
                    + (msg.getEmailError() != null ? msg.getEmailError() : "Check SMTP settings."));
        }
    }
}
