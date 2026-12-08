import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Day 7 - Practical Exercise 7: UDP Square Client
 * Sends a number to UDPSquareServer (port 6001) and prints its square.
 *
 * Usage:
 *   javac UDPSquareClient.java
 *   java UDPSquareClient        (interactive mode)
 *   java UDPSquareClient 12     (command-line argument)
 */
public class UDPSquareClient {
    public static void main(String[] args) {
        String host = "localhost";
        int port = 6001;
        String input;

        if (args.length > 0) {
            input = args[0].trim();
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.print("Enter a number to square: ");
            input = sc.nextLine().trim();
        }

        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(5000);

            byte[] sendBytes = input.getBytes(StandardCharsets.UTF_8);
            InetAddress ip = InetAddress.getByName(host);

            DatagramPacket sendPacket = new DatagramPacket(sendBytes, sendBytes.length, ip, port);
            socket.send(sendPacket);

            byte[] recvBuffer = new byte[1024];
            DatagramPacket recvPacket = new DatagramPacket(recvBuffer, recvBuffer.length);
            socket.receive(recvPacket);

            String response = new String(
                    recvPacket.getData(), 0, recvPacket.getLength(), StandardCharsets.UTF_8);
            System.out.println("Server says: " + response);
        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}
