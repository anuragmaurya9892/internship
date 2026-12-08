import java.net.*;

/**
 * Day 7 - Lab 1 & Practical Exercise 1: InetAddress Class Demo
 * Retrieves and displays the IP address(es) of a website and local host info.
 *
 * Usage:
 *   javac InetAddressDemo.java
 *   java InetAddressDemo
 *   java InetAddressDemo www.github.com
 */
public class InetAddressDemo {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "www.google.com";

        try {
            // Local machine address
            InetAddress local = InetAddress.getLocalHost();
            System.out.println("Local Host Name: " + local.getHostName());
            System.out.println("Local IP Address: " + local.getHostAddress());
            System.out.println();

            // Primary IP address of the requested website
            InetAddress ip = InetAddress.getByName(host);
            System.out.println("Host Name: " + ip.getHostName());
            System.out.println("IP Address: " + ip.getHostAddress());

            // All IP addresses associated with the hostname
            InetAddress[] allIps = InetAddress.getAllByName(host);
            System.out.println("\nAll IP Addresses for " + host + ":");
            for (InetAddress addr : allIps) {
                System.out.println(" - " + addr.getHostAddress());
            }
        } catch (UnknownHostException e) {
            System.out.println("Could not resolve host '" + host + "': " + e.getMessage());
        }
    }
}
