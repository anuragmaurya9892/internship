import java.net.*;

/**
 * Day 7 - Lab 2 & Practical Exercise 2: URL Class Demo
 * Extracts protocol, host, port, path, query, and file components from a URL.
 *
 * Usage:
 *   javac URLDemo.java
 *   java URLDemo
 *   java URLDemo https://example.com:8080/blog?search=java
 */
public class URLDemo {
    public static void main(String[] args) {
        String urlString = (args.length > 0)
                ? args[0]
                : "https://www.google.com/search?q=java";

        try {
            URL url = URI.create(urlString).toURL();

            System.out.println("URL:      " + url);
            System.out.println("Protocol: " + url.getProtocol());
            System.out.println("Host:     " + url.getHost());
            System.out.println("Port:     " + url.getPort() + " (default: " + url.getDefaultPort() + ")");
            System.out.println("Path:     " + url.getPath());
            System.out.println("Query:    " + url.getQuery());
            System.out.println("File:     " + url.getFile());
        } catch (MalformedURLException | IllegalArgumentException e) {
            System.out.println("Invalid URL: " + e.getMessage());
        }
    }
}
