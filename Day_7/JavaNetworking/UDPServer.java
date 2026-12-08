import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 - Lab 5 & Practical Exercise 6: UDP Server Program
 * Listens on UDP port 6000, receives a datagram from a client, and replies.
 *
 * Run this first in Terminal 1:
 *   javac UDPServer.java
 *   java UDPServer
 */
public class UDPServer {
    public static final int PORT = 6000;

    public static void main(String[] args) {
        try (DatagramSocket ds = new DatagramSocket(PORT)) {
            byte[] receiveData = new byte[1024];
            DatagramPacket receivePacket = new DatagramPacket(receiveData, receiveData.length);

            System.out.println("UDP Server Waiting on port " + PORT + "...");
            ds.receive(receivePacket);

            String message = new String(
                    receivePacket.getData(),
                    0,
                    receivePacket.getLength(),
                    StandardCharsets.UTF_8);

            System.out.println("Client says: " + message);

            String reply = "Hello Client!";
            byte[] sendData = reply.getBytes(StandardCharsets.UTF_8);

            DatagramPacket sendPacket = new DatagramPacket(
                    sendData,
                    sendData.length,
                    receivePacket.getAddress(),
                    receivePacket.getPort());

            ds.send(sendPacket);
        } catch (Exception e) {
            System.out.println(e);
        }
    }
}
