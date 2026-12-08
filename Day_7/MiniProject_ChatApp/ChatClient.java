import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 Mini Project: Live Terminal Chat Client (Standalone - share ONLY this file with friends!)
 * Connects to ChatServer hosted on Railway, Fly.io, Cloud VM, Pinggy/Playit/ngrok, Tailscale, or LAN.
 *
 * Usage:
 *   javac ChatClient.java
 *   java ChatClient                                   (interactive prompt - supports pasting host:port!)
 *   java ChatClient your-app.fly.dev:7000             (host:port format)
 *   java ChatClient monorail.proxy.rlwy.net 41234     (host and port as separate args)
 *   java ChatClient tcp://0.tcp.in.ngrok.io:14829     (also strips tcp:// automatically)
 */
public class ChatClient {
    private static final int DEFAULT_PORT = 7000;
    private static final int CONNECT_TIMEOUT_MS = 8000;

    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String RED = "\u001B[31m";
    private static final String CLEAR_LINE = "\r\u001B[2K";

    private static volatile boolean connected = false;
    private static volatile boolean joinedChat = false;
    private static volatile boolean exiting = false;

    public static void main(String[] args) {
        BufferedReader console = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));

        try {
            String host;
            int port = DEFAULT_PORT;

            if (args.length >= 1) {
                String[] parsed = parseHostAndPort(args[0], DEFAULT_PORT);
                host = parsed[0];
                port = Integer.parseInt(parsed[1]);
                if (args.length >= 2) {
                    port = Integer.parseInt(args[1].trim());
                }
            } else {
                System.out.println("================================================");
                System.out.println("        JAVA LIVE TERMINAL CHAT CLIENT          ");
                System.out.println("================================================");
                System.out.print("Enter Server Address (IP or host:port) [localhost]: ");
                String hostInput = console.readLine();
                String cleaned = (hostInput == null) ? "" : hostInput.replace("\uFEFF", "").trim();

                if (cleaned.isEmpty()) {
                    host = "localhost";
                    System.out.print("Enter Server Port [Enter for " + DEFAULT_PORT + "]: ");
                    String portInput = console.readLine();
                    if (portInput != null && !portInput.replace("\uFEFF", "").trim().isEmpty()) {
                        port = Integer.parseInt(portInput.replace("\uFEFF", "").trim());
                    }
                } else {
                    String[] parsed = parseHostAndPort(cleaned, -1);
                    host = parsed[0];
                    int extractedPort = Integer.parseInt(parsed[1]);
                    if (extractedPort > 0) {
                        port = extractedPort;
                    } else {
                        System.out.print("Enter Server Port [Enter for " + DEFAULT_PORT + "]: ");
                        String portInput = console.readLine();
                        if (portInput != null && !portInput.replace("\uFEFF", "").trim().isEmpty()) {
                            port = Integer.parseInt(portInput.replace("\uFEFF", "").trim());
                        }
                    }
                }
            }

            System.out.println(YELLOW + "Connecting to " + host + ":" + port + "..." + RESET);

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                socket.setTcpNoDelay(true);
                socket.setKeepAlive(true);
                connected = true;

                System.out.println(GREEN + "Connected to ChatServer at " + host + ":" + port + "!" + RESET);

                try (BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(
                             new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                    Thread readerThread = new Thread(() -> {
                        try {
                            String serverMsg;
                            while ((serverMsg = in.readLine()) != null) {
                                if (serverMsg.startsWith("[Server] Joined as '")) {
                                    joinedChat = true;
                                }
                                printIncoming(serverMsg);
                            }
                        } catch (IOException ignored) {
                        } finally {
                            connected = false;
                            System.out.println(CLEAR_LINE + RED + "Disconnected from server." + RESET);
                            if (!exiting) {
                                System.exit(0);
                            }
                        }
                    }, "Chat-Receiver");
                    readerThread.setDaemon(true);
                    readerThread.start();

                    String input;
                    while (connected && (input = console.readLine()) != null) {
                        input = input.replace("\uFEFF", "");
                        String trimmed = input.trim();

                        if (joinedChat && trimmed.equalsIgnoreCase("/clear")) {
                            System.out.print("\u001B[H\u001B[2J");
                            System.out.flush();
                            showPrompt();
                            continue;
                        }

                        out.println(input);

                        if (joinedChat && (trimmed.equalsIgnoreCase("/quit") || trimmed.equalsIgnoreCase("/exit"))) {
                            exiting = true;
                            break;
                        }

                        if (joinedChat) {
                            showPrompt();
                        }
                    }

                    readerThread.join(500);
                }
            }
        } catch (NumberFormatException e) {
            System.out.println(RED + "Invalid port number. Example: java ChatClient host:7000" + RESET);
        } catch (UnknownHostException e) {
            System.out.println(RED + "Unknown host: " + e.getMessage() + RESET);
            System.out.println(YELLOW + "Double-check the server domain or IP address." + RESET);
        } catch (SocketTimeoutException e) {
            System.out.println(RED + "Connection timed out!" + RESET);
            printTroubleshootingTips();
        } catch (ConnectException e) {
            System.out.println(RED + "Connection refused: " + e.getMessage() + RESET);
            printTroubleshootingTips();
        } catch (IOException | InterruptedException e) {
            System.out.println(RED + "ChatClient error: " + e.getMessage() + RESET);
        }
    }

    /**
     * Parses "tcp://host:port", "host:port", or "host" into [host, portString].
     */
    private static String[] parseHostAndPort(String raw, int fallbackPort) {
        String s = raw.replace("\uFEFF", "").trim();
        if (s.toLowerCase().startsWith("tcp://")) {
            s = s.substring(6);
        } else if (s.toLowerCase().startsWith("http://")) {
            s = s.substring(7);
        } else if (s.toLowerCase().startsWith("https://")) {
            s = s.substring(8);
        }
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        int lastColon = s.lastIndexOf(':');
        if (lastColon > 0 && s.indexOf(':') == lastColon) {
            String hostPart = s.substring(0, lastColon).trim();
            String portPart = s.substring(lastColon + 1).trim();
            Integer.parseInt(portPart); // validate numeric
            return new String[]{hostPart, portPart};
        }
        return new String[]{s, String.valueOf(fallbackPort)};
    }

    private static synchronized void printIncoming(String msg) {
        String colored;
        if (msg.startsWith("[Server]")) {
            colored = YELLOW + msg + RESET;
        } else if (msg.contains("[PM from ") || msg.contains("[PM to ")) {
            colored = MAGENTA + msg + RESET;
        } else if (msg.contains("] * ")) {
            colored = CYAN + msg + RESET;
        } else {
            colored = msg;
        }

        System.out.println(CLEAR_LINE + colored);
        if (joinedChat && connected) {
            showPrompt();
        }
    }

    private static synchronized void showPrompt() {
        System.out.print(GREEN + "You > " + RESET);
        System.out.flush();
    }

    private static void printTroubleshootingTips() {
        System.out.println(YELLOW + "\nTroubleshooting tips:" + RESET);
        System.out.println("  1. Make sure ChatServer is running (locally or on Railway/Fly.io/VM).");
        System.out.println("  2. Verify the exact public host and port (e.g., proxy.rlwy.net:12345).");
        System.out.println("  3. If hosted on a Cloud VM or LAN PC, ensure TCP port 7000 is allowed in Firewall.");
    }
}
