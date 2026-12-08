import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Day 7 - Practical Exercise 8: Client-Server Student Information System (Server)
 * Multi-client TCP server storing student records in memory.
 *
 * Protocol (line-based):
 *   LIST
 *   GET <id>
 *   SEARCH <nameKeyword>
 *   ADD <name>|<course>|<gpa>
 *   UPDATE <id>|<name>|<course>|<gpa>
 *   DELETE <id>
 *   QUIT
 * Each response ends with a line containing "END".
 *
 * Usage:
 *   javac StudentInfoServer.java
 *   java StudentInfoServer
 */
public class StudentInfoServer {
    public static final int PORT = 5002;

    static class Student {
        final int id;
        String name;
        String course;
        double gpa;

        Student(int id, String name, String course, double gpa) {
            this.id = id;
            this.name = name;
            this.course = course;
            this.gpa = gpa;
        }

        @Override
        public String toString() {
            return String.format("ID: %-4d | Name: %-18s | Course: %-20s | GPA: %.2f",
                    id, name, course, gpa);
        }
    }

    private static final ConcurrentMap<Integer, Student> students = new ConcurrentHashMap<>();
    private static final AtomicInteger nextId = new AtomicInteger(101);

    static {
        addInitialStudent("Aarav Sharma", "Computer Science", 8.9);
        addInitialStudent("Priya Patel", "Information Tech", 9.2);
        addInitialStudent("Rohan Verma", "Data Science", 8.4);
    }

    private static void addInitialStudent(String name, String course, double gpa) {
        int id = nextId.getAndIncrement();
        students.put(id, new Student(id, name, course, gpa));
    }

    public static void main(String[] args) {
        ExecutorService pool = Executors.newCachedThreadPool();
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Student Information Server started on port " + PORT + "...");
            while (true) {
                Socket client = serverSocket.accept();
                System.out.println("Client connected: " + client.getRemoteSocketAddress());
                pool.submit(() -> handleClient(client));
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        } finally {
            pool.shutdown();
        }
    }

    private static void handleClient(Socket socket) {
        try (Socket s = socket;
             BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
             PrintWriter out = new PrintWriter(s.getOutputStream(), true)) {

            out.println("Connected to Student Information System Server (Port " + PORT + ")");
            out.println("END");

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] parts = line.split("\\s+", 2);
                String command = parts[0].toUpperCase(Locale.ROOT);
                String payload = (parts.length > 1) ? parts[1].trim() : "";

                switch (command) {
                    case "LIST":
                        if (students.isEmpty()) {
                            out.println("No students found.");
                        } else {
                            students.values().stream()
                                    .sorted(Comparator.comparingInt(st -> st.id))
                                    .forEach(st -> out.println(st.toString()));
                        }
                        break;

                    case "GET":
                        handleGet(payload, out);
                        break;

                    case "SEARCH":
                        handleSearch(payload, out);
                        break;

                    case "ADD":
                        handleAdd(payload, out);
                        break;

                    case "UPDATE":
                        handleUpdate(payload, out);
                        break;

                    case "DELETE":
                        handleDelete(payload, out);
                        break;

                    case "QUIT":
                        out.println("Goodbye!");
                        out.println("END");
                        return;

                    default:
                        out.println("Unknown command: " + command);
                        break;
                }
                out.println("END");
            }
        } catch (IOException e) {
            System.out.println("Client disconnected: " + e.getMessage());
        }
    }

    private static void handleGet(String payload, PrintWriter out) {
        try {
            int id = Integer.parseInt(payload);
            Student st = students.get(id);
            out.println(st != null ? st.toString() : "Student with ID " + id + " not found.");
        } catch (NumberFormatException e) {
            out.println("ERROR: Invalid student ID.");
        }
    }

    private static void handleSearch(String keyword, PrintWriter out) {
        if (keyword.isEmpty()) {
            out.println("ERROR: Provide a search keyword.");
            return;
        }
        String lower = keyword.toLowerCase(Locale.ROOT);
        List<Student> matches = new ArrayList<>();
        for (Student st : students.values()) {
            if (st.name.toLowerCase(Locale.ROOT).contains(lower)
                    || st.course.toLowerCase(Locale.ROOT).contains(lower)) {
                matches.add(st);
            }
        }
        if (matches.isEmpty()) {
            out.println("No matching students found for '" + keyword + "'.");
        } else {
            matches.sort(Comparator.comparingInt(st -> st.id));
            matches.forEach(st -> out.println(st.toString()));
        }
    }

    private static void handleAdd(String payload, PrintWriter out) {
        String[] fields = payload.split("\\|");
        if (fields.length != 3) {
            out.println("ERROR: Format must be ADD name|course|gpa");
            return;
        }
        try {
            String name = fields[0].trim();
            String course = fields[1].trim();
            double gpa = Double.parseDouble(fields[2].trim());
            if (name.isEmpty() || course.isEmpty()) {
                out.println("ERROR: Name and course cannot be empty.");
                return;
            }
            int id = nextId.getAndIncrement();
            Student st = new Student(id, name, course, gpa);
            students.put(id, st);
            out.println("Added -> " + st);
        } catch (NumberFormatException e) {
            out.println("ERROR: GPA must be a valid number.");
        }
    }

    private static void handleUpdate(String payload, PrintWriter out) {
        String[] fields = payload.split("\\|");
        if (fields.length != 4) {
            out.println("ERROR: Format must be UPDATE id|name|course|gpa");
            return;
        }
        try {
            int id = Integer.parseInt(fields[0].trim());
            Student existing = students.get(id);
            if (existing == null) {
                out.println("Student with ID " + id + " not found.");
                return;
            }
            String name = fields[1].trim();
            String course = fields[2].trim();
            double gpa = Double.parseDouble(fields[3].trim());
            Student updated = new Student(id, name, course, gpa);
            students.put(id, updated);
            out.println("Updated -> " + updated);
        } catch (NumberFormatException e) {
            out.println("ERROR: ID and GPA must be valid numbers.");
        }
    }

    private static void handleDelete(String payload, PrintWriter out) {
        try {
            int id = Integer.parseInt(payload);
            Student removed = students.remove(id);
            out.println(removed != null
                    ? "Deleted -> " + removed
                    : "Student with ID " + id + " not found.");
        } catch (NumberFormatException e) {
            out.println("ERROR: Invalid student ID.");
        }
    }
}
