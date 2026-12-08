import java.net.*;
import java.util.Enumeration;

/**
 * Day 7 - Section 8 Extra Example: URI and NetworkInterface Classes
 * Demonstrates the remaining classes listed in the "Important Classes of java.net" table:
 *   - java.net.URI
 *   - java.net.NetworkInterface
 *
 * Usage:
 *   javac NetworkInterfaceAndURIDemo.java
 *   java NetworkInterfaceAndURIDemo
 */
public class NetworkInterfaceAndURIDemo {
    public static void main(String[] args) {
        System.out.println("=== 1. URI Class Demo ===");
        try {
            URI uri = new URI("https://example.com:8080/blog/post?search=java&sort=asc#header");
            System.out.println("URI:       " + uri);
            System.out.println("Scheme:    " + uri.getScheme());
            System.out.println("Authority: " + uri.getAuthority());
            System.out.println("Host:      " + uri.getHost());
            System.out.println("Port:      " + uri.getPort());
            System.out.println("Path:      " + uri.getPath());
            System.out.println("Query:     " + uri.getQuery());
            System.out.println("Fragment:  " + uri.getFragment());
        } catch (URISyntaxException e) {
            System.out.println("Invalid URI: " + e.getMessage());
        }

        System.out.println("\n=== 2. NetworkInterface Class Demo ===");
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp()) {
                    continue;
                }
                System.out.println("Interface: " + ni.getName() + " (" + ni.getDisplayName() + ")");
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    System.out.println("   IP: " + addr.getHostAddress());
                }
            }
        } catch (SocketException e) {
            System.out.println("Error listing network interfaces: " + e.getMessage());
        }
    }
}
