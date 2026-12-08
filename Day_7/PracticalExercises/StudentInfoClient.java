import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Day 7 - Practical Exercise 8: Client-Server Student Information System (Client)
 * Connects to StudentInfoServer on localhost:5002 and provides an interactive menu.
 *
 * Usage:
 *   javac StudentInfoClient.java
 *   java StudentInfoClient
 */
public class StudentInfoClient {
    public static void main(String[] args) {
        String host = (args.length > 0) ? args[0] : "localhost";
        int port = (args.length > 1) ? Integer.parseInt(args[1]) : 5002;

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner sc = new Scanner(System.in)) {

            readResponse(in);

            while (true) {
                System.out.println("\n=== Student Information System ===");
                System.out.println("1. List All Students");
                System.out.println("2. Get Student by ID");
                System.out.println("3. Search Student by Name/Course");
                System.out.println("4. Add Student");
                System.out.println("5. Update Student");
                System.out.println("6. Delete Student");
                System.out.println("7. Exit");
                System.out.print("Choose an option: ");

                if (!sc.hasNextLine()) {
                    break;
                }
                String choice = sc.nextLine().replace("\uFEFF", "").trim();

                switch (choice) {
                    case "1":
                        out.println("LIST");
                        readResponse(in);
                        break;

                    case "2":
                        System.out.print("Enter Student ID: ");
                        out.println("GET " + sc.nextLine().trim());
                        readResponse(in);
                        break;

                    case "3":
                        System.out.print("Enter name or course keyword: ");
                        out.println("SEARCH " + sc.nextLine().trim());
                        readResponse(in);
                        break;

                    case "4":
                        System.out.print("Enter Name: ");
                        String name = sc.nextLine().trim();
                        System.out.print("Enter Course: ");
                        String course = sc.nextLine().trim();
                        System.out.print("Enter GPA: ");
                        String gpa = sc.nextLine().trim();
                        out.println("ADD " + name + "|" + course + "|" + gpa);
                        readResponse(in);
                        break;

                    case "5":
                        System.out.print("Enter Student ID to update: ");
                        String uId = sc.nextLine().trim();
                        System.out.print("Enter New Name: ");
                        String uName = sc.nextLine().trim();
                        System.out.print("Enter New Course: ");
                        String uCourse = sc.nextLine().trim();
                        System.out.print("Enter New GPA: ");
                        String uGpa = sc.nextLine().trim();
                        out.println("UPDATE " + uId + "|" + uName + "|" + uCourse + "|" + uGpa);
                        readResponse(in);
                        break;

                    case "6":
                        System.out.print("Enter Student ID to delete: ");
                        out.println("DELETE " + sc.nextLine().trim());
                        readResponse(in);
                        break;

                    case "7":
                        out.println("QUIT");
                        readResponse(in);
                        return;

                    default:
                        System.out.println("Invalid choice. Please enter 1-7.");
                }
            }
        } catch (IOException e) {
            System.out.println("Connection error: " + e.getMessage());
        }
    }

    private static void readResponse(BufferedReader in) throws IOException {
        System.out.println("----------------------------------------");
        String line;
        while ((line = in.readLine()) != null && !"END".equals(line)) {
            System.out.println(line);
        }
        System.out.println("----------------------------------------");
    }
}
