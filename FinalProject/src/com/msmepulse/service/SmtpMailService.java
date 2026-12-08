package com.msmepulse.service;

import com.msmepulse.model.Message;
import jakarta.mail.Authenticator;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Jakarta Mail SMTP service for Business <-> Admin email delivery.
 * Configured via config/mail.properties (packaged to classpath) or MSME_SMTP_* environment variables.
 */
public class SmtpMailService {
    private static final Logger LOGGER = Logger.getLogger(SmtpMailService.class.getName());
    private static final String PLACEHOLDER_PASSWORD = "YOUR_16_CHAR_APP_PASSWORD";

    public static final class SmtpConfig {
        private final boolean enabled;
        private final String host;
        private final int port;
        private final String username;
        private final String password;
        private final String fromEmail;
        private final String fromName;
        private final boolean starttls;
        private final boolean ssl;
        private final int timeoutMs;
        private final boolean imapEnabled;
        private final String imapHost;
        private final int imapPort;
        private final int imapPollSeconds;

        public SmtpConfig(boolean enabled, String host, int port, String username, String password,
                          String fromEmail, String fromName, boolean starttls, boolean ssl, int timeoutMs,
                          boolean imapEnabled, String imapHost, int imapPort, int imapPollSeconds) {
            this.enabled = enabled;
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
            this.fromEmail = fromEmail;
            this.fromName = fromName;
            this.starttls = starttls;
            this.ssl = ssl;
            this.timeoutMs = timeoutMs;
            this.imapEnabled = imapEnabled;
            this.imapHost = imapHost;
            this.imapPort = imapPort;
            this.imapPollSeconds = imapPollSeconds;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public String getHost() {
            return host;
        }

        public int getPort() {
            return port;
        }

        public String getUsername() {
            return username;
        }

        public String getFromEmail() {
            return fromEmail;
        }

        public String getFromName() {
            return fromName;
        }

        public boolean isStarttls() {
            return starttls;
        }

        public boolean isSsl() {
            return ssl;
        }

        public int getTimeoutMs() {
            return timeoutMs;
        }

        public boolean isImapEnabled() {
            return imapEnabled;
        }

        public String getImapHost() {
            return imapHost;
        }

        public int getImapPort() {
            return imapPort;
        }

        public int getImapPollSeconds() {
            return imapPollSeconds;
        }

        public boolean isReadyToSend() {
            return enabled
                    && notBlank(host)
                    && port > 0
                    && notBlank(fromEmail)
                    && (!notBlank(username) || (notBlank(password) && !PLACEHOLDER_PASSWORD.equals(password.trim())));
        }

        public boolean isImapReady() {
            return imapEnabled
                    && notBlank(imapHost)
                    && imapPort > 0
                    && notBlank(username)
                    && notBlank(password)
                    && !PLACEHOLDER_PASSWORD.equals(password.trim());
        }

        String getPasswordInternal() {
            return password;
        }
    }

    public static final class DeliveryResult {
        private final String status;
        private final String detail;
        private final String internetMessageId;

        public DeliveryResult(String status, String detail) {
            this(status, detail, null);
        }

        public DeliveryResult(String status, String detail, String internetMessageId) {
            this.status = status;
            this.detail = detail;
            this.internetMessageId = internetMessageId;
        }

        public static DeliveryResult sent(String internetMessageId) {
            return new DeliveryResult(Message.STATUS_SENT, null, internetMessageId);
        }

        public static DeliveryResult disabled(String reason) {
            return new DeliveryResult(Message.STATUS_DISABLED, reason, null);
        }

        public static DeliveryResult failed(String error) {
            return new DeliveryResult(Message.STATUS_FAILED, error, null);
        }

        public String getStatus() {
            return status;
        }

        public String getDetail() {
            return detail;
        }

        public String getInternetMessageId() {
            return internetMessageId;
        }

        public boolean isSent() {
            return Message.STATUS_SENT.equals(status);
        }
    }

    public SmtpConfig loadConfig() {
        Properties props = new Properties();
        boolean loaded = false;

        try (InputStream in = SmtpMailService.class.getClassLoader().getResourceAsStream("mail.properties")) {
            if (in != null) {
                props.load(in);
                loaded = true;
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Unable to read mail.properties from classpath", e);
        }

        if (!loaded) {
            Path localConfig = Path.of("config", "mail.properties");
            if (Files.isRegularFile(localConfig)) {
                try (InputStream in = new FileInputStream(localConfig.toFile())) {
                    props.load(in);
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Unable to read config/mail.properties", e);
                }
            }
        }

        boolean enabled = parseBoolean(resolve("MSME_SMTP_ENABLED", props, "mail.enabled", "false"), false);
        String host = resolve("MSME_SMTP_HOST", props, "mail.host", "smtp.gmail.com");
        int port = parseInt(resolve("MSME_SMTP_PORT", props, "mail.port", "587"), 587);
        String username = resolve("MSME_SMTP_USERNAME", props, "mail.username", "");
        String password = resolveRaw("MSME_SMTP_PASSWORD", props, "mail.password", "");
        String fromEmail = resolve("MSME_SMTP_FROM", props, "mail.from", username);
        String fromName = resolve("MSME_SMTP_FROM_NAME", props, "mail.fromName", "MSME Pulse");
        boolean starttls = parseBoolean(resolve("MSME_SMTP_STARTTLS", props, "mail.starttls", "true"), true);
        boolean ssl = parseBoolean(resolve("MSME_SMTP_SSL", props, "mail.ssl", "false"), false);
        int timeoutMs = parseInt(resolve("MSME_SMTP_TIMEOUT_MS", props, "mail.timeoutMs", "10000"), 10000);

        boolean imapEnabled = parseBoolean(resolve("MSME_IMAP_ENABLED", props, "mail.imap.enabled", "false"), false);
        String imapHost = resolve("MSME_IMAP_HOST", props, "mail.imap.host", "imap.gmail.com");
        int imapPort = parseInt(resolve("MSME_IMAP_PORT", props, "mail.imap.port", "993"), 993);
        int imapPollSeconds = Math.max(15, parseInt(resolve("MSME_IMAP_POLL_SECONDS", props, "mail.imap.pollSeconds", "60"), 60));

        return new SmtpConfig(enabled, host, port, username, password, fromEmail, fromName,
                starttls, ssl, timeoutMs, imapEnabled, imapHost, imapPort, imapPollSeconds);
    }

    public DeliveryResult sendEmail(String toEmail, String replyToEmail, String replyToName,
                                    String subject, String textBody) {
        SmtpConfig config = loadConfig();

        if (!config.isEnabled()) {
            return DeliveryResult.disabled(
                    "SMTP delivery is disabled. Set mail.enabled=true and your Gmail App Password in config/mail.properties."
            );
        }

        if (!config.isReadyToSend()) {
            return DeliveryResult.disabled(
                    "SMTP credentials incomplete. Replace YOUR_16_CHAR_APP_PASSWORD in config/mail.properties with a Gmail App Password."
            );
        }

        String safeTo = sanitizeHeader(toEmail);
        String safeSubject = sanitizeHeader(subject);
        String safeReplyTo = sanitizeHeader(replyToEmail);
        String safeReplyToName = sanitizeHeader(replyToName);

        if (!notBlank(safeTo)) {
            return DeliveryResult.failed("Recipient email address is missing.");
        }

        Properties mailProps = new Properties();
        mailProps.put("mail.transport.protocol", "smtp");
        mailProps.put("mail.smtp.host", config.getHost());
        mailProps.put("mail.smtp.port", String.valueOf(config.getPort()));
        mailProps.put("mail.smtp.connectiontimeout", String.valueOf(config.getTimeoutMs()));
        mailProps.put("mail.smtp.timeout", String.valueOf(config.getTimeoutMs()));
        mailProps.put("mail.smtp.writetimeout", String.valueOf(config.getTimeoutMs()));

        boolean useAuth = notBlank(config.getUsername());
        mailProps.put("mail.smtp.auth", String.valueOf(useAuth));

        if (config.isStarttls()) {
            mailProps.put("mail.smtp.starttls.enable", "true");
            mailProps.put("mail.smtp.starttls.required", "true");
            mailProps.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
            mailProps.put("mail.smtp.ssl.trust", config.getHost());
        }
        if (config.isSsl()) {
            mailProps.put("mail.smtp.ssl.enable", "true");
            mailProps.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
            mailProps.put("mail.smtp.ssl.trust", config.getHost());
        }

        Authenticator authenticator = useAuth ? new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.getUsername(), config.getPasswordInternal());
            }
        } : null;

        Session session = Session.getInstance(mailProps, authenticator);

        try {
            MimeMessage mime = new MimeMessage(session);
            if (notBlank(config.getFromName())) {
                mime.setFrom(new InternetAddress(sanitizeHeader(config.getFromEmail()),
                        sanitizeHeader(config.getFromName()), StandardCharsets.UTF_8.name()));
            } else {
                mime.setFrom(new InternetAddress(sanitizeHeader(config.getFromEmail())));
            }
            mime.setRecipients(jakarta.mail.Message.RecipientType.TO, InternetAddress.parse(safeTo, true));

            if (notBlank(safeReplyTo)) {
                InternetAddress replyAddress = notBlank(safeReplyToName)
                        ? new InternetAddress(safeReplyTo, safeReplyToName, StandardCharsets.UTF_8.name())
                        : new InternetAddress(safeReplyTo);
                mime.setReplyTo(new InternetAddress[]{replyAddress});
            }

            mime.setSubject(safeSubject, StandardCharsets.UTF_8.name());
            mime.setSentDate(new Date());
            mime.setText(textBody == null ? "" : textBody, StandardCharsets.UTF_8.name());
            mime.saveChanges();
            String messageId = sanitizeHeader(mime.getMessageID());

            Transport.send(mime);
            return DeliveryResult.sent(notBlank(messageId) ? messageId : null);
        } catch (MessagingException | UnsupportedEncodingException e) {
            LOGGER.log(Level.WARNING, "SMTP delivery failed to " + safeTo, e);
            return DeliveryResult.failed(summarizeError(e));
        }
    }

    public static String sanitizeHeader(String value) {
        if (value == null) {
            return "";
        }
        return value.replaceAll("[\\r\\n]+", " ").trim();
    }

    private static String summarizeError(Throwable e) {
        String msg = e.getMessage();
        Throwable cause = e.getCause();
        if ((msg == null || msg.isBlank()) && cause != null) {
            msg = cause.getMessage();
        }
        if (msg == null || msg.isBlank()) {
            return "SMTP server rejected or timed out the request.";
        }
        String singleLine = msg.replaceAll("[\\r\\n]+", " ").trim();
        return singleLine.length() > 220 ? singleLine.substring(0, 220) + "..." : singleLine;
    }

    private static String resolve(String envKey, Properties props, String propKey, String defaultVal) {
        String env = System.getenv(envKey);
        if (notBlank(env)) {
            return env.trim();
        }
        String prop = props.getProperty(propKey);
        return notBlank(prop) ? prop.trim() : defaultVal;
    }

    private static String resolveRaw(String envKey, Properties props, String propKey, String defaultVal) {
        String env = System.getenv(envKey);
        if (env != null && !env.isEmpty()) {
            return env;
        }
        String prop = props.getProperty(propKey);
        return prop != null ? prop.trim() : defaultVal;
    }

    private static boolean parseBoolean(String value, boolean fallback) {
        if (!notBlank(value)) {
            return fallback;
        }
        return "true".equalsIgnoreCase(value.trim()) || "1".equals(value.trim()) || "yes".equalsIgnoreCase(value.trim());
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
