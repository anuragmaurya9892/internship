import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Day 7 - Lab Guide Extra Example: Interactive Two-Way TCP Client
 * Connects to TwoWayTCPServer on localhost:5003 and exchanges multiple messages
 * until the user types "quit" (matches Lab Guide p. 5 demonstration).
 *
 * Run this in Terminal 2 after starting TwoWayTCPServer:
 *   javac TwoWayTCPClient.java
 *   java TwoWayTCPClient
 */
public class TwoWayTCPClient {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5003;

        try (Socket socket = new Socket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             Scanner sc = new Scanner(System.in)) {

            System.out.println("TCP Client launched, using server: " + host + ", Port: " + port);

            while (true) {
                System.out.print("Enter any string now, (quit) to end: ");
                if (!sc.hasNextLine()) {
                    break;
                }
                String userInput = sc.nextLine();
                out.println(userInput);

                if ("quit".equalsIgnoreCase(userInput.trim())) {
                    String bye = in.readLine();
                    System.out.println("[TCPClient] Server says: " + bye);
                    break;
                }

                System.out.println("[TCPClient] Send out user input [" + userInput + "] to Server.");
                String response = in.readLine();
                System.out.println("[TCPClient] Get response [" + response + "] from Server.");
            }
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
