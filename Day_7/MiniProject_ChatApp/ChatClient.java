import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 Mini Project: Live Terminal Chat Client (Standalone - share ONLY this file with your friend!)
 * Connects to ChatServer over LAN, Hotspot, VPN (Tailscale/ZeroTier), or TCP Tunnel (ngrok/playit).
 *
 * Usage:
 *   javac ChatClient.java
 *   java ChatClient                       (interactive prompt for Server IP & Port)
 *   java ChatClient 192.168.1.45          (connect to friend's PC on default port 7000)
 *   java ChatClient 192.168.1.45 7000     (connect with custom host and port)
 */
public class ChatClient {
    private static final int DEFAULT_PORT = 7000;
    private static final int CONNECT_TIMEOUT_MS = 5000;

    // ANSI escape codes (supported natively on Windows Terminal, PowerShell, VS Code, macOS, Linux)
    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[36m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String RED = "\u001B[31m";
    private static final String CLEAR_LINE = "\r\u001B[2K";

    private static volatile boolean connected = false;
    private static volatile boolean joinedChat = false;

    public static void main(String[] args) {
        BufferedReader console = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));

        try {
            String host;
            int port = DEFAULT_PORT;

            if (args.length >= 1) {
                host = args[0].trim();
                if (args.length >= 2) {
                    port = Integer.parseInt(args[1].trim());
                }
            } else {
                System.out.println("==========================================");
                System.out.println("     JAVA LIVE TERMINAL CHAT CLIENT       ");
                System.out.println("==========================================");
                System.out.print("Enter Server IP [Enter for localhost]: ");
                String hostInput = console.readLine();
                host = (hostInput == null || hostInput.trim().isEmpty())
                        ? "localhost"
                        : hostInput.replace("\uFEFF", "").trim();

                System.out.print("Enter Server Port [Enter for " + DEFAULT_PORT + "]: ");
                String portInput = console.readLine();
                if (portInput != null && !portInput.replace("\uFEFF", "").trim().isEmpty()) {
                    port = Integer.parseInt(portInput.replace("\uFEFF", "").trim());
                }
            }

            System.out.println(YELLOW + "Connecting to " + host + ":" + port + "..." + RESET);

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
                socket.setTcpNoDelay(true);
                connected = true;

                System.out.println(GREEN + "Connected to ChatServer at " + host + ":" + port + "!" + RESET);

                try (BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                     PrintWriter out = new PrintWriter(
                             new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

                    // Background listener prints incoming messages immediately as they arrive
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
                            // Closed cleanly on /quit or server shutdown
                        } finally {
                            connected = false;
                            System.out.println(CLEAR_LINE + RED + "Disconnected from server." + RESET);
                        }
                    }, "Chat-Receiver");
                    readerThread.setDaemon(true);
                    readerThread.start();

                    // Main thread reads user input and sends live to server
                    String input;
                    while (connected && (input = console.readLine()) != null) {
                        input = input.replace("\uFEFF", "");
                        String trimmed = input.trim();

                        if (trimmed.equalsIgnoreCase("/clear")) {
                            System.out.print("\u001B[H\u001B[2J");
                            System.out.flush();
                            showPrompt();
                            continue;
                        }

                        out.println(input);

                        if (trimmed.equalsIgnoreCase("/quit") || trimmed.equalsIgnoreCase("/exit")) {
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
            System.out.println(RED + "Invalid port number. Please enter a number like 7000." + RESET);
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
        System.out.println(YELLOW + "\nTroubleshooting tips for connecting to another PC:" + RESET);
        System.out.println("  1. Make sure ChatServer is already running on the host PC.");
        System.out.println("  2. Verify the host PC's IP address and port (default 7000).");
        System.out.println("  3. Both PCs must be on the same Wi-Fi/Hotspot (or use Tailscale/ngrok).");
        System.out.println("  4. On Windows host PC, allow TCP port 7000 through Windows Defender Firewall.");
    }
}
