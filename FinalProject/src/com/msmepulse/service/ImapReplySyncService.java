package com.msmepulse.service;

import com.msmepulse.dao.BusinessDAO;
import com.msmepulse.dao.MessageDAO;
import com.msmepulse.dao.UserDAO;
import com.msmepulse.model.Business;
import com.msmepulse.model.Message;
import com.msmepulse.model.User;
import com.msmepulse.util.DateUtil;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.FetchProfile;
import jakarta.mail.Folder;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Polls Gmail via IMAP (imaps) to import direct email replies from Business Owners (INBOX)
 * and direct email replies from Admin ([Gmail]/Sent Mail) into the in-app Messages threads.
 * Unrelated personal emails are ignored; imported emails are deduplicated by RFC 5322 Message-ID.
 */
public class ImapReplySyncService {
    private static final Logger LOGGER = Logger.getLogger(ImapReplySyncService.class.getName());
    private static final Object SYNC_LOCK = new Object();
    private static volatile long lastSyncEpochMs = 0L;
    private static final long MIN_AUTO_SYNC_INTERVAL_MS = 15_000L;
    private static final int MAX_INBOX_SCAN = 40;
    private static final int MAX_SENT_SCAN = 30;

    private static final Pattern BUSINESS_TAG_PATTERN = Pattern.compile("\\[MSME Pulse[^\\]]*#B(\\d+)[^\\]]*\\]", Pattern.CASE_INSENSITIVE);
    private static final Pattern SUBJECT_TAG_STRIP = Pattern.compile("\\[MSME Pulse[^\\]]*\\]\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern MESSAGE_ID_TOKEN = Pattern.compile("<[^>\\s]+>");
    private static final Pattern ON_WROTE_LINE = Pattern.compile("^On\\s+.+wrote:\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ON_START_LINE = Pattern.compile("^On\\s+(Mon|Tue|Wed|Thu|Fri|Sat|Sun|[A-Z][a-z]{2},|\\d{4}).*", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORIGINAL_MSG_LINE = Pattern.compile("^-{2,}\\s*(Original Message|Forwarded message)\\s*-{2,}.*", Pattern.CASE_INSENSITIVE);

    private final SmtpMailService smtpMailService = new SmtpMailService();
    private final MessageDAO messageDAO = new MessageDAO();
    private final UserDAO userDAO = new UserDAO();
    private final BusinessDAO businessDAO = new BusinessDAO();

    public static final class SyncResult {
        private final boolean attempted;
        private final int importedCount;
        private final String error;

        public SyncResult(boolean attempted, int importedCount, String error) {
            this.attempted = attempted;
            this.importedCount = importedCount;
            this.error = error;
        }

        public static SyncResult skipped() {
            return new SyncResult(false, 0, null);
        }

        public static SyncResult success(int importedCount) {
            return new SyncResult(true, importedCount, null);
        }

        public static SyncResult failure(String error) {
            return new SyncResult(true, 0, error);
        }

        public boolean isAttempted() {
            return attempted;
        }

        public int getImportedCount() {
            return importedCount;
        }

        public String getError() {
            return error;
        }
    }

    public SyncResult syncReplies(boolean force) {
        SmtpMailService.SmtpConfig config = smtpMailService.loadConfig();
        if (!config.isImapReady()) {
            return SyncResult.skipped();
        }

        long now = System.currentTimeMillis();
        if (!force && (now - lastSyncEpochMs) < MIN_AUTO_SYNC_INTERVAL_MS) {
            return SyncResult.skipped();
        }

        synchronized (SYNC_LOCK) {
            now = System.currentTimeMillis();
            if (!force && (now - lastSyncEpochMs) < MIN_AUTO_SYNC_INTERVAL_MS) {
                return SyncResult.skipped();
            }

            User admin = userDAO.findPrimaryAdmin();
            if (admin == null || admin.getEmail() == null || admin.getEmail().isBlank()) {
                return SyncResult.skipped();
            }

            int imported = 0;
            Store store = null;
            try {
                Properties props = new Properties();
                props.put("mail.store.protocol", "imaps");
                props.put("mail.imaps.host", config.getImapHost());
                props.put("mail.imaps.port", String.valueOf(config.getImapPort()));
                props.put("mail.imaps.ssl.enable", "true");
                props.put("mail.imaps.ssl.protocols", "TLSv1.2 TLSv1.3");
                props.put("mail.imaps.ssl.trust", config.getImapHost());
                props.put("mail.imaps.connectiontimeout", String.valueOf(config.getTimeoutMs()));
                props.put("mail.imaps.timeout", String.valueOf(config.getTimeoutMs()));
                props.put("mail.imaps.writetimeout", String.valueOf(config.getTimeoutMs()));

                Session session = Session.getInstance(props);
                store = session.getStore("imaps");
                store.connect(config.getImapHost(), config.getImapPort(),
                        config.getUsername(), config.getPasswordInternal());

                // 1. Scan INBOX for Owner -> Admin replies
                imported += scanInboxFolder(store, admin);

                // 2. Scan Sent folder for direct Admin -> Owner replies sent from Gmail
                imported += scanSentFolder(store, admin);

                lastSyncEpochMs = System.currentTimeMillis();
                if (imported > 0) {
                    LOGGER.info("IMAP sync imported " + imported + " email reply(ies) into MSME Pulse.");
                }
                return SyncResult.success(imported);
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "IMAP reply sync failed: " + e.getMessage(), e);
                return SyncResult.failure(summarizeError(e));
            } finally {
                if (store != null) {
                    try {
                        store.close();
                    } catch (MessagingException ignored) {
                        // Best-effort cleanup
                    }
                }
            }
        }
    }

    private int scanInboxFolder(Store store, User admin) throws MessagingException {
        Folder inbox = store.getFolder("INBOX");
        if (!inbox.exists()) {
            return 0;
        }
        int imported = 0;
        try {
            inbox.open(Folder.READ_ONLY);
            int total = inbox.getMessageCount();
            if (total <= 0) {
                return 0;
            }
            int start = Math.max(1, total - MAX_INBOX_SCAN + 1);
            jakarta.mail.Message[] rawMessages = inbox.getMessages(start, total);
            prefetchHeaders(inbox, rawMessages);

            String adminEmailLower = admin.getEmail().trim().toLowerCase(Locale.ROOT);

            for (jakarta.mail.Message mail : rawMessages) {
                try {
                    String internetMsgId = normalizeMessageId(firstHeader(mail, "Message-ID"));
                    if (internetMsgId == null || messageDAO.existsByInternetMessageId(internetMsgId)) {
                        continue;
                    }

                    String fromEmail = extractFirstEmail(mail.getFrom());
                    if (fromEmail == null || fromEmail.equalsIgnoreCase(adminEmailLower) || isSystemSender(fromEmail)) {
                        continue;
                    }

                    String rawSubject = mail.getSubject() == null ? "" : mail.getSubject();
                    List<String> refIds = extractReferencedMessageIds(mail);

                    Long businessId = resolveBusinessIdFromReferences(refIds);
                    if (businessId == null) {
                        businessId = extractBusinessIdFromSubject(rawSubject);
                    }

                    User senderOwner = userDAO.findByEmail(fromEmail);
                    if (senderOwner != null && !"OWNER".equalsIgnoreCase(senderOwner.getRole())) {
                        senderOwner = null;
                    }

                    if (businessId == null && senderOwner != null) {
                        businessId = senderOwner.getBusinessId();
                    }

                    if (businessId == null) {
                        // Unrelated email in Gmail INBOX — ignore
                        continue;
                    }

                    Business business = businessDAO.findById(businessId);
                    if (business == null) {
                        continue;
                    }
                    User ownerUser = senderOwner != null && senderOwner.getBusinessId() == businessId
                            ? senderOwner
                            : userDAO.findPrimaryOwnerByBusiness(businessId);
                    if (ownerUser == null) {
                        continue;
                    }

                    String replyBody = stripQuotedReply(extractPlainText(mail));
                    if (replyBody.isBlank()) {
                        continue;
                    }
                    if (!fromEmail.equalsIgnoreCase(ownerUser.getEmail())) {
                        replyBody = "[Sent from " + fromEmail + "]\n\n" + replyBody;
                    }

                    Message saved = new Message();
                    saved.setBusinessId(businessId);
                    saved.setSenderUserId(ownerUser.getId());
                    saved.setSenderRole("OWNER");
                    saved.setRecipientEmail(admin.getEmail());
                    saved.setSubject(cleanSubject(rawSubject));
                    saved.setBody(limitLength(replyBody, 4000));
                    saved.setEmailStatus(Message.STATUS_RECEIVED);
                    saved.setInternetMessageId(internetMsgId);
                    saved.setRead(false);
                    saved.setCreatedAt(resolveMessageTimestamp(mail));

                    messageDAO.insert(saved);
                    imported++;
                } catch (Exception itemEx) {
                    LOGGER.log(Level.FINE, "Skipped inbox message during IMAP sync", itemEx);
                }
            }
        } finally {
            if (inbox.isOpen()) {
                try {
                    inbox.close(false);
                } catch (MessagingException ignored) {
                    // Ignore close error
                }
            }
        }
        return imported;
    }

    private int scanSentFolder(Store store, User admin) throws MessagingException {
        Folder sent = resolveSentFolder(store);
        if (sent == null) {
            return 0;
        }
        int imported = 0;
        try {
            sent.open(Folder.READ_ONLY);
            int total = sent.getMessageCount();
            if (total <= 0) {
                return 0;
            }
            int start = Math.max(1, total - MAX_SENT_SCAN + 1);
            jakarta.mail.Message[] rawMessages = sent.getMessages(start, total);
            prefetchHeaders(sent, rawMessages);

            String adminEmailLower = admin.getEmail().trim().toLowerCase(Locale.ROOT);

            for (jakarta.mail.Message mail : rawMessages) {
                try {
                    String internetMsgId = normalizeMessageId(firstHeader(mail, "Message-ID"));
                    if (internetMsgId == null || messageDAO.existsByInternetMessageId(internetMsgId)) {
                        continue;
                    }

                    String fromEmail = extractFirstEmail(mail.getFrom());
                    if (fromEmail == null || !fromEmail.equalsIgnoreCase(adminEmailLower)) {
                        continue;
                    }

                    String rawSubject = mail.getSubject() == null ? "" : mail.getSubject();
                    List<String> refIds = extractReferencedMessageIds(mail);

                    // Resolve target business ONLY via known MSME Pulse thread or registered OWNER recipient
                    Long businessId = resolveBusinessIdFromReferences(refIds);
                    if (businessId == null) {
                        businessId = extractBusinessIdFromSubject(rawSubject);
                    }

                    List<String> toEmails = extractAllEmails(mail.getRecipients(jakarta.mail.Message.RecipientType.TO));
                    User matchedOwner = null;
                    for (String to : toEmails) {
                        if (to.equalsIgnoreCase(adminEmailLower)) {
                            continue;
                        }
                        User candidate = userDAO.findByEmail(to);
                        if (candidate != null && "OWNER".equalsIgnoreCase(candidate.getRole())) {
                            matchedOwner = candidate;
                            break;
                        }
                    }

                    if (businessId == null && matchedOwner != null) {
                        businessId = matchedOwner.getBusinessId();
                    }

                    if (businessId == null) {
                        // Personal sent email unrelated to MSME Pulse — ignore
                        continue;
                    }

                    Business business = businessDAO.findById(businessId);
                    if (business == null) {
                        continue;
                    }
                    User ownerUser = matchedOwner != null && matchedOwner.getBusinessId() == businessId
                            ? matchedOwner
                            : userDAO.findPrimaryOwnerByBusiness(businessId);
                    if (ownerUser == null) {
                        continue;
                    }

                    String replyBody = stripQuotedReply(extractPlainText(mail));
                    if (replyBody.isBlank()) {
                        continue;
                    }

                    Message saved = new Message();
                    saved.setBusinessId(businessId);
                    saved.setSenderUserId(admin.getId());
                    saved.setSenderRole("ADMIN");
                    saved.setRecipientEmail(ownerUser.getEmail());
                    saved.setSubject(cleanSubject(rawSubject));
                    saved.setBody(limitLength(replyBody, 4000));
                    saved.setEmailStatus(Message.STATUS_RECEIVED);
                    saved.setInternetMessageId(internetMsgId);
                    saved.setRead(false);
                    saved.setCreatedAt(resolveMessageTimestamp(mail));

                    messageDAO.insert(saved);
                    imported++;
                } catch (Exception itemEx) {
                    LOGGER.log(Level.FINE, "Skipped sent message during IMAP sync", itemEx);
                }
            }
        } finally {
            if (sent.isOpen()) {
                try {
                    sent.close(false);
                } catch (MessagingException ignored) {
                    // Ignore close error
                }
            }
        }
        return imported;
    }

    private Folder resolveSentFolder(Store store) throws MessagingException {
        String[] candidates = {"[Gmail]/Sent Mail", "[Google Mail]/Sent Mail", "Sent", "Sent Messages", "INBOX.Sent"};
        for (String name : candidates) {
            Folder f = store.getFolder(name);
            if (f != null && f.exists()) {
                return f;
            }
        }
        return null;
    }

    private void prefetchHeaders(Folder folder, jakarta.mail.Message[] messages) throws MessagingException {
        FetchProfile fp = new FetchProfile();
        fp.add(FetchProfile.Item.ENVELOPE);
        fp.add("Message-ID");
        fp.add("In-Reply-To");
        fp.add("References");
        folder.fetch(messages, fp);
    }

    private Long resolveBusinessIdFromReferences(List<String> refIds) {
        for (String refId : refIds) {
            Message existing = messageDAO.findByInternetMessageId(refId);
            if (existing != null) {
                return existing.getBusinessId();
            }
        }
        return null;
    }

    public static Long extractBusinessIdFromSubject(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        Matcher m = BUSINESS_TAG_PATTERN.matcher(subject);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    public static String cleanSubject(String rawSubject) {
        if (rawSubject == null || rawSubject.isBlank()) {
            return "(No Subject)";
        }
        String cleaned = SUBJECT_TAG_STRIP.matcher(SmtpMailService.sanitizeHeader(rawSubject)).replaceAll("").trim();
        if (cleaned.isEmpty()) {
            return "(No Subject)";
        }
        return cleaned.length() > 160 ? cleaned.substring(0, 160) : cleaned;
    }

    /**
     * Strips quoted previous-email history (Gmail "On ... wrote:", ">" quotes, Outlook separators)
     * so only the new reply text is displayed inside the app thread.
     */
    public static String stripQuotedReply(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        String normalized = rawText.replace("\r\n", "\n").replace("\r", "\n");
        String[] lines = normalized.split("\n", -1);
        List<String> kept = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (ON_WROTE_LINE.matcher(trimmed).matches()
                    || ORIGINAL_MSG_LINE.matcher(trimmed).matches()) {
                break;
            }
            // Handle 2-line wrapped Gmail quote header: "On Tue, Dec 8, 2026 at 7:45 AM ... \n wrote:"
            if (ON_START_LINE.matcher(trimmed).matches() && i + 1 < lines.length) {
                String nextTrimmed = lines[i + 1].trim();
                if (nextTrimmed.toLowerCase(Locale.ROOT).endsWith("wrote:")) {
                    break;
                }
            }
            if (trimmed.startsWith(">")) {
                break;
            }
            kept.add(lines[i]);
        }

        // Trim trailing blank lines
        while (!kept.isEmpty() && kept.get(kept.size() - 1).trim().isEmpty()) {
            kept.remove(kept.size() - 1);
        }
        String result = String.join("\n", kept).trim();
        return result.isEmpty() ? normalized.trim() : result;
    }

    private static List<String> extractReferencedMessageIds(jakarta.mail.Message mail) throws MessagingException {
        Set<String> ids = new LinkedHashSet<>();
        addTokens(ids, mail.getHeader("In-Reply-To"));
        addTokens(ids, mail.getHeader("References"));
        return new ArrayList<>(ids);
    }

    private static void addTokens(Set<String> out, String[] headers) {
        if (headers == null) {
            return;
        }
        for (String h : headers) {
            if (h == null) continue;
            Matcher m = MESSAGE_ID_TOKEN.matcher(h);
            while (m.find()) {
                String normalized = normalizeMessageId(m.group());
                if (normalized != null) {
                    out.add(normalized);
                }
            }
        }
    }

    private static String firstHeader(jakarta.mail.Message mail, String name) throws MessagingException {
        String[] vals = mail.getHeader(name);
        return (vals != null && vals.length > 0) ? vals[0] : null;
    }

    private static String normalizeMessageId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.length() > 255 ? trimmed.substring(0, 255) : trimmed;
    }

    private static String extractFirstEmail(Address[] addresses) {
        List<String> list = extractAllEmails(addresses);
        return list.isEmpty() ? null : list.get(0);
    }

    private static List<String> extractAllEmails(Address[] addresses) {
        List<String> emails = new ArrayList<>();
        if (addresses == null) {
            return emails;
        }
        for (Address addr : addresses) {
            if (addr instanceof InternetAddress ia && ia.getAddress() != null && !ia.getAddress().isBlank()) {
                emails.add(ia.getAddress().trim().toLowerCase(Locale.ROOT));
            }
        }
        return emails;
    }

    private static boolean isSystemSender(String email) {
        String lower = email.toLowerCase(Locale.ROOT);
        return lower.startsWith("mailer-daemon@")
                || lower.startsWith("postmaster@")
                || lower.startsWith("noreply@")
                || lower.startsWith("no-reply@");
    }

    private static String extractPlainText(Part part) throws MessagingException, IOException {
        if (part.isMimeType("text/plain")) {
            Object content = part.getContent();
            return content == null ? "" : content.toString();
        }
        if (part.isMimeType("text/html")) {
            Object content = part.getContent();
            return content == null ? "" : htmlToPlainText(content.toString());
        }
        if (part.isMimeType("multipart/*")) {
            Object content = part.getContent();
            if (content instanceof Multipart mp) {
                String htmlFallback = "";
                for (int i = 0; i < mp.getCount(); i++) {
                    BodyPart bp = mp.getBodyPart(i);
                    if (Part.ATTACHMENT.equalsIgnoreCase(bp.getDisposition())) {
                        continue;
                    }
                    if (bp.isMimeType("text/plain")) {
                        String text = extractPlainText(bp);
                        if (!text.isBlank()) {
                            return text;
                        }
                    } else if (bp.isMimeType("multipart/*")) {
                        String nested = extractPlainText(bp);
                        if (!nested.isBlank()) {
                            return nested;
                        }
                    } else if (bp.isMimeType("text/html") && htmlFallback.isEmpty()) {
                        htmlFallback = extractPlainText(bp);
                    }
                }
                return htmlFallback;
            }
        }
        return "";
    }

    private static String htmlToPlainText(String html) {
        if (html == null) {
            return "";
        }
        return html
                .replaceAll("(?is)<style[^>]*>.*?</style>", "")
                .replaceAll("(?is)<script[^>]*>.*?</script>", "")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|li|tr)>", "\n")
                .replaceAll("<[^>]+>", "")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .trim();
    }

    private static LocalDateTime resolveMessageTimestamp(jakarta.mail.Message mail) throws MessagingException {
        Date d = mail.getSentDate();
        if (d == null) {
            d = mail.getReceivedDate();
        }
        if (d == null) {
            return DateUtil.now();
        }
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(d.getTime()), DateUtil.BUSINESS_ZONE);
    }

    private static String limitLength(String value, int maxLen) {
        if (value == null) return "";
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    private static String summarizeError(Throwable e) {
        String msg = e.getMessage();
        if (msg == null || msg.isBlank()) {
            return "Unable to connect to IMAP server.";
        }
        String single = msg.replaceAll("[\\r\\n]+", " ").trim();
        return single.length() > 180 ? single.substring(0, 180) + "..." : single;
    }
}
