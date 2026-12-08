import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Day 7 - Practical Exercise 5: TCP Sum Client
 * Sends two numbers to TCPSumServer (port 5001) and displays the returned sum.
 *
 * Usage:
 *   javac TCPSumClient.java
 *   java TCPSumClient            (interactive mode)
 *   java TCPSumClient 15 27      (command-line arguments)
 */
public class TCPSumClient {
    public static void main(String[] args) {
        String host = "localhost";
        int port = 5001;
        String num1;
        String num2;

        if (args.length >= 2) {
            num1 = args[0];
            num2 = args[1];
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.print("Enter first number: ");
            num1 = sc.nextLine().trim();
            System.out.print("Enter second number: ");
            num2 = sc.nextLine().trim();
        }

        try (Socket socket = new Socket(host, port);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println(num1);
            out.println(num2);

            String response = in.readLine();
            System.out.println("Server response: " + response);
        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
