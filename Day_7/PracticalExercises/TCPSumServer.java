import java.io.*;
import java.net.*;

/**
 * Day 7 - Practical Exercise 5: TCP Sum Server
 * Receives two numbers from a TCP client and returns their sum.
 *
 * Usage:
 *   javac TCPSumServer.java
 *   java TCPSumServer          (handles clients continuously)
 *   java TCPSumServer --once   (handles a single client then exits)
 */
public class TCPSumServer {
    public static final int PORT = 5001;

    public static void main(String[] args) {
        boolean once = args.length > 0 && "--once".equalsIgnoreCase(args[0]);

        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("TCP Sum Server listening on port " + PORT + "...");

            do {
                try (Socket socket = server.accept();
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                    System.out.println("Client connected: " + socket.getRemoteSocketAddress());

                    String firstLine = in.readLine();
                    String secondLine = in.readLine();

                    if (firstLine == null || secondLine == null) {
                        out.println("ERROR: Expected two numbers.");
                        continue;
                    }

                    try {
                        double num1 = Double.parseDouble(firstLine.trim());
                        double num2 = Double.parseDouble(secondLine.trim());
                        double sum = num1 + num2;

                        String formattedSum = (sum == Math.rint(sum))
                                ? String.valueOf((long) sum)
                                : String.valueOf(sum);

                        System.out.println("Received: " + firstLine.trim() + " and " + secondLine.trim()
                                + " -> Sum = " + formattedSum);
                        out.println("Sum = " + formattedSum);
                    } catch (NumberFormatException e) {
                        out.println("ERROR: Invalid number format.");
                    }
                }
            } while (!once);
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
