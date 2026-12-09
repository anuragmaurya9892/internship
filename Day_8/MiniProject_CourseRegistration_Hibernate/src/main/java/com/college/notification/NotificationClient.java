package com.college.notification;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * TCP Client used by {@link com.college.servlet.EnrollServlet} (and standalone flows)
 * to notify {@link NotificationServer} whenever a student registers for or drops a course.
 */
public class NotificationClient {

    public static final String DEFAULT_HOST = "localhost";
    private static final int CONNECT_TIMEOUT_MS = 1500;
    private static final int READ_TIMEOUT_MS = 2000;

    private final String host;
    private final int port;

    public NotificationClient() {
        this(resolveConfiguredHost(), NotificationServer.resolveConfiguredPort());
    }

    public NotificationClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public static String resolveConfiguredHost() {
        String host = System.getProperty("notification.host");
        if (host == null || host.isBlank()) {
            host = System.getenv("NOTIFICATION_HOST");
        }
        return (host == null || host.isBlank()) ? DEFAULT_HOST : host.trim();
    }

    /**
     * Sends a structured TCP enrollment notification to the NotificationServer.
     *
     * @return the server's {@code ACK|...} line if delivered, or {@code null} if the server is offline
     */
    public String notifyCourseRegistration(
            String studentName,
            String studentEmail,
            String courseName,
            int remainingSeats) {

        String payload = String.format(
                "EVENT=COURSE_REGISTERED|STUDENT=%s|EMAIL=%s|COURSE=%s|REMAINING_SEATS=%d",
                sanitize(studentName), sanitize(studentEmail), sanitize(courseName), remainingSeats);
        return sendRaw(payload);
    }

    /**
     * Sends a structured TCP course-drop notification to the NotificationServer.
     */
    public String notifyCourseDrop(String studentName, String studentEmail, int courseId) {
        String payload = String.format(
                "EVENT=COURSE_DROPPED|STUDENT=%s|EMAIL=%s|COURSE_ID=%d",
                sanitize(studentName), sanitize(studentEmail), courseId);
        return sendRaw(payload);
    }

    public String sendRaw(String payload) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);

            try (PrintWriter out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                out.println(payload);
                return in.readLine();
            }
        } catch (IOException e) {
            // Do not fail a committed DB enrollment if the TCP NotificationServer is currently offline
            System.err.println("[NotificationClient] NotificationServer unreachable at "
                    + host + ":" + port + " (" + e.getMessage() + ")");
            return null;
        }
    }

    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("|", "/").replace("\r", " ").replace("\n", " ").trim();
    }
}
