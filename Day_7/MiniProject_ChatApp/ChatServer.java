import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;

/**
 * Day 7 Mini Project: Cloud-Ready Live Multi-Client Terminal Chat Server
 * Deployable on Railway (TCP Proxy), Fly.io, Docker, any Cloud VM, or local LAN/Hotspot.
 *
 * Configuration (CLI args override environment variables):
 *   PORT           (env) or first numeric arg / --port <port>       (default: 7000)
 *   CHAT_PASSWORD  (env) or --password <secret>                     (optional room password)
 *
 * Examples:
 *   java ChatServer
 *   java ChatServer 7000
 *   java ChatServer --port 7000 --password mysecret
 *   PORT=7000 CHAT_PASSWORD=mysecret java ChatServer
 */
public class ChatServer {
    public static final int DEFAULT_PORT = 7000;
    private static final int MAX_HISTORY = 20;
    private static final int MAX_CLIENTS = 50;
    private static final int MAX_AUTH_ATTEMPTS = 3;
    private static final int AUTH_TIMEOUT_MS = 60_000;
    private static final int MAX_MESSAGE_LEN = 1000;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final ConcurrentMap<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private static final Deque<String> history = new ConcurrentLinkedDeque<>();
    private static volatile boolean running = true;
    private static volatile String roomPassword = "";
    private static ServerSocket serverSocket;

    public static void main(String[] args) {
        int port = parseEnvPort(DEFAULT_PORT);
        String envPass = System.getenv("CHAT_PASSWORD");
        if (envPass != null && !envPass.trim().isEmpty()) {
            roomPassword = envPass.trim();
        }

        // Parse CLI overrides: [port] [--port N] [--password SECRET]
        for (int i = 0; i < args.length; i++) {
            if ("--port".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                port = Integer.parseInt(args[++i]);
            } else if ("--password".equalsIgnoreCase(args[i]) && i + 1 < args.length) {
                roomPassword = args[++i].trim();
            } else if (args[i].matches("\\d+")) {
                port = Integer.parseInt(args[i]);
            }
        }

        ExecutorService pool = Executors.newCachedThreadPool();

        // Graceful shutdown for Docker / Railway / Fly.io / Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (running) {
                running = false;
                broadcast("[Server] Server is shutting down. Goodbye!", null);
                shutdownAll();
            }
        }, "Shutdown-Hook"));

        try {
            // Dual-stack wildcard bind (accepts both IPv4 and IPv6 - required for Railway/Fly.io TCP Proxy)
            serverSocket = new ServerSocket(port);
            printStartupBanner(port);

            Thread adminThread = new Thread(ChatServer::runAdminConsole, "Server-Admin-Console");
            adminThread.setDaemon(true);
            adminThread.start();

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    if (clients.size() >= MAX_CLIENTS) {
                        rejectBusy(clientSocket);
                        continue;
                    }
                    clientSocket.setTcpNoDelay(true);
                    clientSocket.setKeepAlive(true);
                    System.out.println("[" + timestamp() + "] Incoming connection from "
                            + clientSocket.getRemoteSocketAddress());
                    pool.submit(new ClientHandler(clientSocket));
                } catch (SocketException se) {
                    if (!running) {
                        break;
                    }
                    System.out.println("Socket error: " + se.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("Failed to start ChatServer on port " + port + ": " + e.getMessage());
            System.out.println("Tip: If the port is already in use, try another port: java ChatServer 7070");
        } finally {
            running = false;
            shutdownAll();
            pool.shutdownNow();
        }
    }

    private static int parseEnvPort(int fallback) {
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return fallback;
    }

    private static void rejectBusy(Socket s) {
        try (Socket sock = s;
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8), true)) {
            out.println("[Server] Chat room is currently full. Please try again later.");
        } catch (IOException ignored) {
        }
    }

    private static void printStartupBanner(int port) {
        List<String> lanIps = getReachableIPv4Addresses();
        boolean passEnabled = !roomPassword.isEmpty();

        System.out.println("============================================================");
        System.out.println("           JAVA LIVE TERMINAL CHAT SERVER (TCP)             ");
        System.out.println("============================================================");
        System.out.println(" Listening on : *:" + port + " (IPv4 + IPv6 dual-stack)");
        System.out.println(" Room Auth    : " + (passEnabled ? "Password Protected (ENABLED)" : "Open (set CHAT_PASSWORD to lock)"));
        if (!lanIps.isEmpty()) {
            for (String ip : lanIps) {
                System.out.println(" LAN IP       : " + ip);
            }
            System.out.println("------------------------------------------------------------");
            System.out.println(" Local / LAN connect command:");
            System.out.println("   java ChatClient " + lanIps.get(0) + ":" + port);
        }
        System.out.println("------------------------------------------------------------");
        System.out.println(" Cloud / Internet connect command:");
        System.out.println("   java ChatClient <your-public-host>:<public-port>");
        System.out.println("------------------------------------------------------------");
        System.out.println(" Admin console (local): type to broadcast, or:");
        System.out.println("   /users | /kick <name> | /stop");
        System.out.println("============================================================");
    }

    private static List<String> getReachableIPv4Addresses() {
        List<String> preferred = new ArrayList<>();
        List<String> fallback = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                String display = ni.getDisplayName().toLowerCase(Locale.ROOT);
                boolean looksVirtual = display.contains("virtual") || display.contains("vmware")
                        || display.contains("virtualbox") || display.contains("hyper-v")
                        || display.contains("vethernet") || display.contains("wsl");

                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                        String ip = addr.getHostAddress();
                        if (looksVirtual) {
                            fallback.add(ip + " (" + ni.getDisplayName() + ")");
                        } else {
                            preferred.add(ip);
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
        }
        preferred.addAll(fallback);
        return preferred;
    }

    private static void runAdminConsole() {
        try (BufferedReader console = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line;
            while (running && (line = console.readLine()) != null) {
                line = line.replace("\uFEFF", "").trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.equalsIgnoreCase("/stop") || line.equalsIgnoreCase("/quit")) {
                    System.out.println("[" + timestamp() + "] Shutting down ChatServer...");
                    broadcast("[Server] Server is shutting down. Goodbye!", null);
                    running = false;
                    closeQuietly(serverSocket);
                    break;
                } else if (line.equalsIgnoreCase("/users")) {
                    if (clients.isEmpty()) {
                        System.out.println("[Admin] No users connected.");
                    } else {
                        System.out.println("[Admin] Connected users (" + clients.size() + "):");
                        for (ClientHandler h : clients.values()) {
                            System.out.println("  - " + h.username + " (" + h.remoteAddress + ")");
                        }
                    }
                } else if (line.toLowerCase(Locale.ROOT).startsWith("/kick ")) {
                    String targetName = line.substring(6).trim();
                    ClientHandler target = clients.get(targetName.toLowerCase(Locale.ROOT));
                    if (target == null) {
                        System.out.println("[Admin] User '" + targetName + "' not found.");
                    } else {
                        target.send("[Server] You were disconnected by the host.");
                        target.forceClose();
                        System.out.println("[Admin] Kicked " + target.username);
                    }
                } else {
                    String msg = "[" + timestamp() + "] [Host]: " + line;
                    addHistory(msg);
                    System.out.println(msg);
                    broadcast(msg, null);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static void shutdownAll() {
        for (ClientHandler handler : clients.values()) {
            handler.forceClose();
        }
        clients.clear();
        closeQuietly(serverSocket);
    }

    private static void closeQuietly(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static String timestamp() {
        return LocalTime.now().format(TIME_FMT);
    }

    private static void addHistory(String msg) {
        history.addLast(msg);
        while (history.size() > MAX_HISTORY) {
            history.pollFirst();
        }
    }

    private static void broadcast(String message, ClientHandler exclude) {
        for (ClientHandler handler : clients.values()) {
            if (handler != exclude) {
                handler.send(message);
            }
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final String remoteAddress;
        private PrintWriter out;
        private String username;

        ClientHandler(Socket socket) {
            this.socket = socket;
            this.remoteAddress = String.valueOf(socket.getRemoteSocketAddress());
        }

        synchronized void send(String message) {
            if (out != null) {
                out.println(message);
            }
        }

        void forceClose() {
            closeQuietly(socket);
        }

        @Override
        public void run() {
            try (Socket s = socket;
                 BufferedReader in = new BufferedReader(
                         new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                 PrintWriter writer = new PrintWriter(
                         new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true)) {

                this.out = writer;
                // Protect against silent internet port-scanners during login
                s.setSoTimeout(AUTH_TIMEOUT_MS);

                send("[Server] Welcome to the Live Java Terminal Chat!");

                // Optional room password check
                if (!roomPassword.isEmpty()) {
                    boolean authenticated = false;
                    for (int attempt = 1; attempt <= MAX_AUTH_ATTEMPTS; attempt++) {
                        send("[Server] Enter room password:");
                        String supplied = in.readLine();
                        if (supplied == null) {
                            return;
                        }
                        supplied = supplied.replace("\uFEFF", "").trim();
                        if (roomPassword.equals(supplied)) {
                            authenticated = true;
                            send("[Server] Access granted!");
                            break;
                        }
                        int remaining = MAX_AUTH_ATTEMPTS - attempt;
                        if (remaining > 0) {
                            send("[Server] Incorrect password. Attempts left: " + remaining);
                        } else {
                            send("[Server] Too many failed password attempts. Disconnecting.");
                        }
                    }
                    if (!authenticated) {
                        System.out.println("[" + timestamp() + "] Rejected unauthorized client " + remoteAddress);
                        return;
                    }
                }

                // Register a unique username
                while (running) {
                    send("[Server] Enter your username:");
                    String requested = in.readLine();
                    if (requested == null) {
                        return;
                    }
                    requested = requested.replace("\uFEFF", "").trim();
                    if (requested.isEmpty() || requested.contains(" ") || requested.length() > 20) {
                        send("[Server] Username must be 1-20 characters with no spaces.");
                        continue;
                    }
                    String key = requested.toLowerCase(Locale.ROOT);
                    if (clients.putIfAbsent(key, this) == null) {
                        this.username = requested;
                        break;
                    }
                    send("[Server] Username '" + requested + "' is already taken. Try another.");
                }

                // Remove login timeout once authenticated so idle users stay connected
                s.setSoTimeout(0);

                send("[Server] Joined as '" + username + "'. Type /help for commands.");

                if (!history.isEmpty()) {
                    send("[Server] --- Recent Chat History ---");
                    for (String oldMsg : history) {
                        send(oldMsg);
                    }
                    send("[Server] ---------------------------");
                }

                String joinMsg = "[" + timestamp() + "] * " + username + " joined the chat.";
                System.out.println(joinMsg + " (" + remoteAddress + ")");
                broadcast(joinMsg, this);

                // Main live chat loop
                String line;
                while (running && (line = in.readLine()) != null) {
                    line = line.replace("\uFEFF", "").trim();
                    if (line.isEmpty()) {
                        continue;
                    }
                    if (line.length() > MAX_MESSAGE_LEN) {
                        line = line.substring(0, MAX_MESSAGE_LEN) + "...";
                    }

                    String lower = line.toLowerCase(Locale.ROOT);
                    if (lower.equals("/quit") || lower.equals("/exit")) {
                        send("[Server] Disconnecting. Goodbye, " + username + "!");
                        break;
                    } else if (lower.equals("/help")) {
                        send("[Server] Commands: /users | /pm <user> <msg> | /me <action> | /nick <name> | /clear | /quit");
                    } else if (lower.equals("/users")) {
                        sendOnlineUsers();
                    } else if (lower.startsWith("/pm ") || lower.startsWith("/w ")) {
                        handlePrivateMessage(line);
                    } else if (lower.startsWith("/me ")) {
                        String action = line.substring(4).trim();
                        if (!action.isEmpty()) {
                            String formatted = "[" + timestamp() + "] * " + username + " " + action;
                            addHistory(formatted);
                            System.out.println(formatted);
                            broadcast(formatted, null);
                        }
                    } else if (lower.startsWith("/nick ")) {
                        handleNickChange(line.substring(6).trim());
                    } else {
                        String formatted = "[" + timestamp() + "] " + username + ": " + line;
                        addHistory(formatted);
                        System.out.println(formatted);
                        broadcast(formatted, this);
                    }
                }
            } catch (SocketTimeoutException e) {
                System.out.println("[" + timestamp() + "] Timed out unauthenticated connection " + remoteAddress);
            } catch (IOException e) {
                if (running) {
                    System.out.println("[" + timestamp() + "] Connection lost for "
                            + (username != null ? username : remoteAddress));
                }
            } finally {
                if (username != null) {
                    clients.remove(username.toLowerCase(Locale.ROOT), this);
                    String leaveMsg = "[" + timestamp() + "] * " + username + " left the chat.";
                    System.out.println(leaveMsg);
                    broadcast(leaveMsg, this);
                }
            }
        }

        private void sendOnlineUsers() {
            List<String> names = new ArrayList<>();
            for (ClientHandler h : clients.values()) {
                if (h.username != null) {
                    names.add(h.username);
                }
            }
            names.sort(String.CASE_INSENSITIVE_ORDER);
            send("[Server] Online (" + names.size() + "): " + String.join(", ", names));
        }

        private void handlePrivateMessage(String line) {
            String[] parts = line.split("\\s+", 3);
            if (parts.length < 3) {
                send("[Server] Usage: /pm <username> <message>");
                return;
            }
            String targetName = parts[1];
            String pmText = parts[2];
            ClientHandler target = clients.get(targetName.toLowerCase(Locale.ROOT));
            if (target == null) {
                send("[Server] User '" + targetName + "' is not online.");
                return;
            }
            String time = timestamp();
            target.send("[" + time + "] [PM from " + username + "]: " + pmText);
            send("[" + time + "] [PM to " + target.username + "]: " + pmText);
        }

        private void handleNickChange(String newName) {
            if (newName.isEmpty() || newName.contains(" ") || newName.length() > 20) {
                send("[Server] New username must be 1-20 characters with no spaces.");
                return;
            }
            String newKey = newName.toLowerCase(Locale.ROOT);
            String oldName = this.username;
            String oldKey = oldName.toLowerCase(Locale.ROOT);
            if (newKey.equals(oldKey)) {
                this.username = newName;
                send("[Server] Username updated to '" + newName + "'.");
                return;
            }
            if (clients.putIfAbsent(newKey, this) != null) {
                send("[Server] Username '" + newName + "' is already taken.");
                return;
            }
            clients.remove(oldKey, this);
            this.username = newName;
            String notice = "[" + timestamp() + "] * " + oldName + " is now known as " + newName + ".";
            System.out.println(notice);
            broadcast(notice, null);
        }
    }
}
