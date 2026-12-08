import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 - Practical Exercise 7: UDP Square Server
 * Receives a number from a UDP client, computes its square, and returns the result.
 *
 * Usage:
 *   javac UDPSquareServer.java
 *   java UDPSquareServer          (handles requests continuously)
 *   java UDPSquareServer --once   (handles a single request then exits)
 */
public class UDPSquareServer {
    public static final int PORT = 6001;

    public static void main(String[] args) {
        boolean once = args.length > 0 && "--once".equalsIgnoreCase(args[0]);

        try (DatagramSocket socket = new DatagramSocket(PORT)) {
            System.out.println("UDP Square Server listening on port " + PORT + "...");
            byte[] buffer = new byte[1024];

            do {
                DatagramPacket request = new DatagramPacket(buffer, buffer.length);
                socket.receive(request);

                String payload = new String(
                        request.getData(), 0, request.getLength(), StandardCharsets.UTF_8).trim();

                String reply;
                try {
                    double num = Double.parseDouble(payload);
                    double sq = num * num;
                    String formatted = (sq == Math.rint(sq))
                            ? String.valueOf((long) sq)
                            : String.valueOf(sq);
                    reply = "Square of " + payload + " = " + formatted;
                    System.out.println("Received: " + payload + " -> " + reply);
                } catch (NumberFormatException e) {
                    reply = "ERROR: '" + payload + "' is not a valid number.";
                }

                byte[] replyBytes = reply.getBytes(StandardCharsets.UTF_8);
                DatagramPacket response = new DatagramPacket(
                        replyBytes,
                        replyBytes.length,
                        request.getAddress(),
                        request.getPort());
                socket.send(response);
            } while (!once);
        } catch (Exception e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
