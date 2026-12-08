import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 - Lab 5 & Practical Exercise 6: UDP Client Program
 * Sends a datagram to UDPServer on localhost:6000 and displays the reply.
 *
 * Run this in Terminal 2 after starting UDPServer:
 *   javac UDPClient.java
 *   java UDPClient
 */
public class UDPClient {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 6000;
        String message = (args.length > 2) ? args[2] : "Hello Server!";

        try (DatagramSocket ds = new DatagramSocket()) {
            ds.setSoTimeout(5000);

            byte[] sendData = message.getBytes(StandardCharsets.UTF_8);
            InetAddress ip = InetAddress.getByName(host);

            DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, ip, port);
            ds.send(sendPacket);

            byte[] receiveData = new byte[1024];
            DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);
            ds.receive(receivePacket);

            String response = new String(
                    receivePacket.getData(),
                    0,
                    receivePacket.getLength(),
                    StandardCharsets.UTF_8);

            System.out.println("Server says: " + response);
        } catch (Exception e) {
            System.out.println(e);
        }
    }
}
