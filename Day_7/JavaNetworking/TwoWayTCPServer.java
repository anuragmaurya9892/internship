import java.io.*;
import java.net.*;

/**
 * Day 7 - Lab Guide Extra Example: Interactive Two-Way TCP Server
 * Continuously receives text lines from a TCP client and echoes back an uppercase
 * response until the client sends "quit" (matches Lab Guide p. 5 demonstration).
 *
 * Run this first in Terminal 1:
 *   javac TwoWayTCPServer.java
 *   java TwoWayTCPServer
 */
public class TwoWayTCPServer {
    public static final int PORT = 5003;

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("TCP Server is starting up, listening at port " + PORT + "...");

            try (Socket socket = server.accept();
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                System.out.println("[TCPServer] Client connected: " + socket.getRemoteSocketAddress());

                String request;
                while ((request = in.readLine()) != null) {
                    if ("quit".equalsIgnoreCase(request.trim())) {
                        System.out.println("[TCPServer] Client requested disconnect.");
                        out.println("BYE");
                        break;
                    }
                    System.out.println("[TCPServer] Get request [" + request + "] from Client.");
                    String reply = request.toUpperCase();
                    out.println(reply);
                    System.out.println("[TCPServer] Send out response [" + reply + "] to Client.");
                }
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
