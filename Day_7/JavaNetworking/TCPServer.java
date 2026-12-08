import java.net.*;
import java.io.*;

/**
 * Day 7 - Lab 4 & Practical Exercise 4: TCP Server Program
 * Listens on port 5000, receives a message from a TCP client, and sends a reply.
 *
 * Run this first in Terminal 1:
 *   javac TCPServer.java
 *   java TCPServer
 */
public class TCPServer {
    public static final int PORT = 5000;

    public static void main(String[] args) {
        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("Server waiting for client on port " + server.getLocalPort() + "...");

            try (Socket socket = server.accept();
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                System.out.println("Client connected!");

                String message = in.readLine();
                System.out.println("Client says: " + message);

                out.println("Hello Client! Message received.");
            }
        } catch (Exception e) {
            System.out.println(e);
        }
    }
}
