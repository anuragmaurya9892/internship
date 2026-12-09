package com.college.util;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * SMTP email delivery utility powered by Jakarta Mail (Eclipse Angus).
 * Loads defaults from {@code mail.properties} and supports environment variable overrides
 * ({@code MAIL_HOST}, {@code MAIL_PORT}, {@code MAIL_USERNAME}, {@code MAIL_PASSWORD},
 * {@code MAIL_FROM}, {@code MAIL_STARTTLS}, {@code MAIL_SSL}, {@code APP_BASE_URL},
 * {@code MAIL_DEV_FALLBACK}).
 */
public final class EmailUtil {

    private static final String DEFAULT_HOST = "smtp.gmail.com";
    private static final String DEFAULT_PORT = "587";
    private static final String DEFAULT_FROM = "no-reply@college.edu";
    private static final String DEFAULT_FROM_NAME = "EduEnroll College Portal";

    private EmailUtil() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream input = EmailUtil.class.getClassLoader().getResourceAsStream("mail.properties")) {
            if (input != null) {
                props.load(input);
            }
        } catch (IOException ignored) {
            // Fall back to environment variables and defaults
        }
        return props;
    }

    private static String resolve(Properties props, String envKey, String propKey, String fallback) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = props.getProperty(propKey);
        return (propVal != null && !propVal.isBlank()) ? propVal.trim() : fallback;
    }

    /**
     * Returns {@code true} when SMTP host, username, and password are all configured.
     */
    public static boolean isSmtpConfigured() {
        Properties props = loadProperties();
        String host = resolve(props, "MAIL_HOST", "mail.smtp.host", "");
        String username = resolve(props, "MAIL_USERNAME", "mail.smtp.username", "");
        String password = resolve(props, "MAIL_PASSWORD", "mail.smtp.password", "");
        return !host.isEmpty() && !username.isEmpty() && !password.isEmpty();
    }

    /**
     * Returns {@code true} if local dev preview fallback is enabled when SMTP credentials are absent.
     */
    public static boolean isDevFallbackEnabled() {
        Properties props = loadProperties();
        return Boolean.parseBoolean(resolve(props, "MAIL_DEV_FALLBACK", "mail.dev.fallback", "true"));
    }

    /**
     * Resolves the public base URL used to construct password reset links.
     */
    public static String resolveBaseUrl(String requestDerivedBaseUrl) {
        Properties props = loadProperties();
        String configured = resolve(props, "APP_BASE_URL", "app.base.url", "");
        String chosen = configured.isEmpty() ? requestDerivedBaseUrl : configured;
        while (chosen.endsWith("/")) {
            chosen = chosen.substring(0, chosen.length() - 1);
        }
        return chosen;
    }

    /**
     * Sends a multipart (plain text + HTML) password reset email via configured SMTP server.
     *
     * @throws MessagingException if SMTP authentication, connection, or delivery fails
     */
    public static void sendPasswordResetEmail(
            String recipientEmail,
            String recipientName,
            String resetLink,
            int expiryMinutes) throws MessagingException {

        Properties fileProps = loadProperties();
        String host = resolve(fileProps, "MAIL_HOST", "mail.smtp.host", DEFAULT_HOST);
        String port = resolve(fileProps, "MAIL_PORT", "mail.smtp.port", DEFAULT_PORT);
        String username = resolve(fileProps, "MAIL_USERNAME", "mail.smtp.username", "");
        String password = resolve(fileProps, "MAIL_PASSWORD", "mail.smtp.password", "");
        String fromAddress = resolve(fileProps, "MAIL_FROM", "mail.from",
                username.contains("@") ? username : DEFAULT_FROM);
        String fromName = resolve(fileProps, "MAIL_FROM_NAME", "mail.from.name", DEFAULT_FROM_NAME);
        boolean startTls = Boolean.parseBoolean(resolve(fileProps, "MAIL_STARTTLS", "mail.smtp.starttls", "true"));
        boolean ssl = Boolean.parseBoolean(resolve(fileProps, "MAIL_SSL", "mail.smtp.ssl", "false"));

        if (host.isEmpty() || username.isEmpty() || password.isEmpty()) {
            throw new MessagingException("SMTP credentials are not configured in mail.properties or environment variables.");
        }

        Properties mailProps = new Properties();
        mailProps.put("mail.smtp.auth", "true");
        mailProps.put("mail.smtp.host", host);
        mailProps.put("mail.smtp.port", port);
        mailProps.put("mail.smtp.starttls.enable", String.valueOf(startTls));
        mailProps.put("mail.smtp.ssl.enable", String.valueOf(ssl));
        mailProps.put("mail.smtp.ssl.trust", host);
        mailProps.put("mail.smtp.connectiontimeout", "10000");
        mailProps.put("mail.smtp.timeout", "10000");
        mailProps.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(mailProps, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });

        MimeMessage message = new MimeMessage(session);
        try {
            message.setFrom(new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name()));
        } catch (UnsupportedEncodingException e) {
            message.setFrom(new InternetAddress(fromAddress));
        }
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipientEmail, false));
        message.setSubject("Reset Your EduEnroll Portal Password", StandardCharsets.UTF_8.name());

        String safeDisplayName = (recipientName == null || recipientName.isBlank()) ? "Student" : recipientName.trim();

        String plainText = "Hello " + safeDisplayName + ",\n\n"
                + "We received a request to reset your EduEnroll College Portal password.\n"
                + "Open the one-time link below within " + expiryMinutes + " minutes to choose a new password:\n\n"
                + resetLink + "\n\n"
                + "If you did not request a password reset, you can safely ignore this email.\n\n"
                + "-- EduEnroll College Portal";

        String html = "<!DOCTYPE html><html lang=\"en\"><body style=\"font-family:Arial,sans-serif;color:#0f172a;line-height:1.6;\">"
                + "<div style=\"max-width:560px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px;\">"
                + "<h2 style=\"margin:0 0 12px;color:#3730a3;\">Reset Your Password</h2>"
                + "<p>Hello <strong>" + escapeHtml(safeDisplayName) + "</strong>,</p>"
                + "<p>We received a request to reset the password for your EduEnroll College Portal account.</p>"
                + "<p style=\"margin:24px 0;\">"
                + "<a href=\"" + escapeHtml(resetLink) + "\" "
                + "style=\"display:inline-block;padding:12px 22px;background:#3730a3;color:#ffffff;text-decoration:none;border-radius:8px;font-weight:600;\">"
                + "Reset Password</a></p>"
                + "<p style=\"font-size:13px;color:#475569;\">This single-use link expires in <strong>" + expiryMinutes
                + " minutes</strong>. If the button does not work, copy and paste this URL into your browser:</p>"
                + "<p style=\"font-size:12px;word-break:break-all;color:#334155;\">" + escapeHtml(resetLink) + "</p>"
                + "<hr style=\"border:none;border-top:1px solid #e2e8f0;margin:20px 0;\">"
                + "<p style=\"font-size:12px;color:#64748b;margin:0;\">If you did not request this reset, no changes have been made to your account.</p>"
                + "</div></body></html>";

        MimeMultipart multipart = new MimeMultipart("alternative");

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText(plainText, StandardCharsets.UTF_8.name(), "plain");

        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent(html, "text/html; charset=UTF-8");

        multipart.addBodyPart(textPart);
        multipart.addBodyPart(htmlPart);

        message.setContent(multipart);
        Transport.send(message);
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
