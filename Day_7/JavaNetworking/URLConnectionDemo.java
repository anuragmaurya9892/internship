import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/**
 * Day 7 - Lab 3 & Practical Exercise 3: URLConnection Class Demo
 * Opens a connection to a website, inspects headers, and reads its content.
 *
 * Usage:
 *   javac URLConnectionDemo.java
 *   java URLConnectionDemo
 *   java URLConnectionDemo https://example.com
 */
public class URLConnectionDemo {
    public static void main(String[] args) {
        String urlString = (args.length > 0) ? args[0] : "https://example.com";

        try {
            URL url = URI.create(urlString).toURL();
            URLConnection con = url.openConnection();
            con.setConnectTimeout(5000);
            con.setReadTimeout(5000);
            con.connect();

            System.out.println("URL:            " + urlString);
            System.out.println("Content-Type:   " + con.getContentType());
            System.out.println("Content-Length: " + con.getContentLength());
            System.out.println("----------------------------------------");

            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(con.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    System.out.println(line);
                }
            }
        } catch (Exception e) {
            System.out.println("Error reading URL: " + e);
        }
    }
}
