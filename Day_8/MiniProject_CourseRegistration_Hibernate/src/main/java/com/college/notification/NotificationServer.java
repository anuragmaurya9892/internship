package com.college.notification;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Multi-threaded TCP Notification Server that receives real-time course registration
 * and course drop notifications from the web application's {@link NotificationClient}.
 * <p>
 * Run standalone via:
 * {@code mvn exec:java -Dexec.mainClass="com.college.notification.NotificationServer"}
 */
public class NotificationServer implements AutoCloseable {

    public static final int DEFAULT_PORT = 9090;
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final int requestedPort;
    private ServerSocket serverSocket;
    private ExecutorService workerPool;
    private Thread acceptThread;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final CopyOnWriteArrayList<String> receivedNotifications = new CopyOnWriteArrayList<>();

    public NotificationServer() {
        this(resolveConfiguredPort());
    }

    public NotificationServer(int port) {
        this.requestedPort = port;
    }

    public static int resolveConfiguredPort() {
        String prop = System.getProperty("notification.port");
        if (prop == null || prop.isBlank()) {
            prop = System.getenv("NOTIFICATION_PORT");
        }
        if (prop != null && !prop.isBlank()) {
            try {
                return Integer.parseInt(prop.trim());
            } catch (NumberFormatException ignored) {
                // Fall back to default port
            }
        }
        return DEFAULT_PORT;
    }

    public void start() throws IOException {
        if (running.compareAndSet(false, true)) {
            this.serverSocket = new ServerSocket(requestedPort);
            this.workerPool = Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "notification-worker");
                t.setDaemon(true);
                return t;
            });

            this.acceptThread = new Thread(this::acceptLoop, "notification-server-accept");
            this.acceptThread.setDaemon(false);
            this.acceptThread.start();

            System.out.println("[NotificationServer] Listening on TCP port " + getListeningPort() + "...");
        }
    }

    public int getListeningPort() {
        return (serverSocket != null) ? serverSocket.getLocalPort() : requestedPort;
    }

    public boolean isRunning() {
        return running.get();
    }

    public List<String> getReceivedNotifications() {
        return Collections.unmodifiableList(receivedNotifications);
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                Socket clientSocket = serverSocket.accept();
                workerPool.submit(() -> handleClient(clientSocket));
            } catch (SocketException e) {
                if (running.get()) {
                    System.err.println("[NotificationServer] Socket error: " + e.getMessage());
                }
                break;
            } catch (IOException e) {
                if (running.get()) {
                    System.err.println("[NotificationServer] Accept error: " + e.getMessage());
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

            s.setSoTimeout(3000);
            String payload = in.readLine();
            if (payload != null && !payload.isBlank()) {
                String timestamp = LocalDateTime.now().format(TS_FMT);
                String formatted = "[" + timestamp + "] " + payload;
                receivedNotifications.add(payload);
                System.out.println("[NotificationServer] RECEIVED -> " + formatted);
                out.println("ACK|DELIVERED|" + timestamp);
            } else {
                out.println("ERR|EMPTY_PAYLOAD");
            }
        } catch (IOException e) {
            System.err.println("[NotificationServer] Client handling error: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        if (running.compareAndSet(true, false)) {
            if (serverSocket != null && !serverSocket.isClosed()) {
                try {
                    serverSocket.close();
                } catch (IOException ignored) {
                    // Best-effort close
                }
            }
            if (workerPool != null) {
                workerPool.shutdownNow();
            }
            System.out.println("[NotificationServer] Stopped cleanly.");
        }
    }

    public static void main(String[] args) throws IOException {
        int port = resolveConfiguredPort();
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }
        NotificationServer server = new NotificationServer(port);
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
        server.start();
        System.out.println("Press Ctrl+C to stop NotificationServer.");
    }
}
