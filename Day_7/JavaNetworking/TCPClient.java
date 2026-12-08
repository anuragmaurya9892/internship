import java.net.*;
import java.io.*;

/**
 * Day 7 - Lab 4 & Practical Exercise 4: TCP Client Program
 * Connects to TCPServer on localhost:5000, sends a message, and prints the reply.
 *
 * Run this in Terminal 2 after starting TCPServer:
 *   javac TCPClient.java
 *   java TCPClient
 */
public class TCPClient {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5000;
        String message = (args.length > 2) ? args[2] : "Hello Server!";

        try (Socket socket = new Socket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println(message);

            String response = in.readLine();
            System.out.println("Server says: " + response);
        } catch (Exception e) {
            System.out.println(e);
        }
    }
}
