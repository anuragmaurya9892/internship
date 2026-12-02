package Day_1_miniProject;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class LibraryManagementSystem {
    private static final String DATA_FILE = "library-data.ser";
    private static final Scanner SC = new Scanner(System.in);
    // A book's natural order is its unique ID.
    static class Book implements Comparable<Book>, Serializable {
        private static final long serialVersionUID = 1L;
        int id;
        String title, author, category;
        double price;
        boolean available = true;
        Book(int id, String title, String author, String category, double price) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.category = category;
            this.price = price;
        }
        @Override
        public int compareTo(Book other) {
            return Integer.compare(this.id, other.id);
        }
        @Override
        public String toString() {
            return id + " | " + title + " | " + author + " | " + category
                    + " | Rs. " + String.format(Locale.US, "%.2f", price)
                    + (available ? " | Available" : " | Issued");
        }
    }
    static class Member implements Serializable {
        private static final long serialVersionUID = 1L;
        int id;
        String name;
        List<Book> issuedBooks = new ArrayList<>();
        Member(int id, String name) {
            this.id = id;
            this.name = name;
        }
        @Override
        public String toString() {
            return id + " | " + name + " | Books issued: " + issuedBooks.size();
        }
    }
    // Generic repository reused for both books and members.
    static class Repository<T> implements Serializable {
        private static final long serialVersionUID = 1L;
        private final Map<Integer, T> items = new LinkedHashMap<>();
        void add(int id, T item) {
            items.put(id, item);
        }
        T findById(int id) {
            return items.get(id);
        }
        T remove(int id) {
            return items.remove(id);
        }
        Collection<T> getAll() {
            return items.values();
        }
        boolean containsId(int id) {
            return items.containsKey(id);
        }
    }
    static class WaitingRequest implements Serializable {
        private static final long serialVersionUID = 1L;
        int bookId, memberId;
        WaitingRequest(int bookId, int memberId) {
            this.bookId = bookId;
            this.memberId = memberId;
        }
    }
    static class Library implements Serializable {
        private static final long serialVersionUID = 1L;
        Repository<Book> books = new Repository<>();
        Repository<Member> members = new Repository<>();
        Set<Integer> usedBookIds = new HashSet<>();
        Queue<WaitingRequest> waitingList = new LinkedList<>();
        LinkedList<String> activityLog = new LinkedList<>();
        void log(String message) {
            activityLog.addFirst(new Date() + " - " + message);
            if (activityLog.size() > 20) activityLog.removeLast();
        }
        boolean addBook(Book book) {
            if (usedBookIds.contains(book.id)) return false;
            books.add(book.id, book);
            usedBookIds.add(book.id);
            log("Added book: " + book.title);
            return true;
        }
        boolean removeBook(int id) {
            Book book = books.findById(id);
            if (book == null || !book.available) return false;
            books.remove(id);
            log("Removed book ID: " + id);
            return true;
        }
        boolean addMember(Member member) {
            if (members.containsId(member.id)) return false;
            members.add(member.id, member);
            log("Registered member: " + member.name);
            return true;
        }
        void issueBook(int bookId, int memberId) {
            Book book = books.findById(bookId);
            Member member = members.findById(memberId);
            if (book == null || member == null) {
                System.out.println("Book ID or member ID was not found.");
                return;
            }
            if (!book.available) {
                waitingList.offer(new WaitingRequest(bookId, memberId));
                System.out.println("Book is already issued. Member added to the FIFO waiting list.");
                log("Waiting request: book " + bookId + ", member " + memberId);
                return;
            }
            book.available = false;
            member.issuedBooks.add(book);
            log("Issued '" + book.title + "' to " + member.name);
            System.out.println("Book issued successfully.");
        }
        void returnBook(int bookId, int memberId) {
            Book book = books.findById(bookId);
            Member member = members.findById(memberId);
            if (book == null || member == null || !member.issuedBooks.contains(book)) {
                System.out.println("This member does not have that book.");
                return;
            }
            member.issuedBooks.remove(book);
            book.available = true;
            log("Returned '" + book.title + "' from " + member.name);
            System.out.println("Book returned successfully.");
            // Serve the earliest waiting request for this book, if possible.
            int count = waitingList.size();
            for (int i = 0; i < count; i++) {
                WaitingRequest request = waitingList.poll();
                if (request.bookId == bookId && book.available) {
                    Member nextMember = members.findById(request.memberId);
                    if (nextMember != null) {
                        book.available = false;
                        nextMember.issuedBooks.add(book);
                        log("Waiting-list issue: '" + book.title + "' to " + nextMember.name);
                        System.out.println("Book automatically issued to waiting member: "
                        + nextMember.name);
                    }
                    break;
                } else {
                    waitingList.offer(request);
                }
            }
        }
        List<Book> search(String keyword) {
            String key = keyword.toLowerCase(Locale.ROOT);
            return books.getAll().stream()
            .filter(b -> b.title.toLowerCase(Locale.ROOT).contains(key)
            || b.author.toLowerCase(Locale.ROOT).contains(key)
            || b.category.toLowerCase(Locale.ROOT).contains(key))
            .collect(Collectors.toList());
        }
        List<Book> sortedBooks(String choice) {
            List<Book> result = new ArrayList<>(books.getAll());
            if ("1".equals(choice)) {
                result.sort(Comparator.comparing(b -> b.title.toLowerCase(Locale.ROOT)));
            } else if ("2".equals(choice)) {
                result.sort(Comparator.comparingDouble((Book b) -> b.price).reversed());
            } else if ("3".equals(choice)) {
                result.sort(Comparator.comparing(b -> b.author.toLowerCase(Locale.ROOT)));
            } else {
                Collections.sort(result); // natural order: book ID
            }
            return result;
        }
        void showReports() {
            System.out.println("\n--- Books per category ---");
            Map<String, Long> counts = books.getAll().stream()
            .collect(Collectors.groupingBy(b -> b.category, TreeMap::new,
            Collectors.counting()));
            counts.forEach((category, count) ->
            System.out.println(category + ": " + count));
            double totalValue = books.getAll().stream()
            .mapToDouble(b -> b.price).sum();
            System.out.printf(Locale.US, "Total catalogue value: Rs. %.2f%n", totalValue);
            books.getAll().stream()
            .max(Comparator.comparingDouble(b -> b.price))
            .ifPresent(b -> System.out.println("Most expensive: " + b));
            System.out.println("\n--- Members with issued books ---");
            members.getAll().stream()
            .filter(m -> !m.issuedBooks.isEmpty())
            .forEach(m -> {
                System.out.println(m.name + ":");
                m.issuedBooks.forEach(b -> System.out.println(" " + b.title));
            });
            TreeSet<String> categories = books.getAll().stream()
            .map(b -> b.category)
            .collect(Collectors.toCollection(TreeSet::new));
            System.out.println("Unique categories (sorted): " + categories);
        }
        void exportIssuedReport() throws IOException {
            try (BufferedWriter writer = new BufferedWriter(new FileWriter("report.txt"))) {
                writer.write("LIBRARY – ISSUED BOOKS REPORT");
                writer.newLine();
                writer.write("================================");
                writer.newLine();
                for (Member member : members.getAll()) {
                    for (Book book : member.issuedBooks) {
                        writer.write("Member: " + member.name + " (ID " + member.id
                        + ") | Book: " + book.title + " (ID " + book.id + ")");
                        writer.newLine();
                    }
                }
            }
            System.out.println("Issued-books report exported to report.txt");
        }
        void showActivity() {
            if (activityLog.isEmpty()) {
                System.out.println("No activity recorded.");
                return;
            }
            ListIterator<String> it = activityLog.listIterator();
            while (it.hasNext()) System.out.println(it.next());
        }
    }
    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(SC.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid whole number.");
            }
        }
    }
    private static double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double value = Double.parseDouble(SC.nextLine().trim());
                if (value < 0) throw new NumberFormatException();
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Enter a valid non-negative amount.");
            }
        }
    }
    private static String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = SC.nextLine().trim();
            if (!value.isEmpty()) return value;
            System.out.println("This field cannot be empty.");
        }
    }
    private static void saveLibrary(Library library) {
        try (ObjectOutputStream out =
        new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            out.writeObject(library);
            System.out.println("Library data saved.");
        } catch (IOException e) {
            System.out.println("Could not save data: " + e.getMessage());
        }
    }
    private static Library loadLibrary() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return new Library();
        try (ObjectInputStream in =
        new ObjectInputStream(new FileInputStream(file))) {
            Object obj = in.readObject();
            if (obj instanceof Library) {
                System.out.println("Previous library data loaded.");
                return (Library) obj;
            }
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Could not load saved data: " + e.getMessage());
        }
        return new Library();
    }
    private static void printBooks(Collection<Book> books) {
        if (books.isEmpty()) {
            System.out.println("No books found.");
        } else {
            books.forEach(System.out::println); // method reference
        }
    }
    private static void menu() {
        System.out.println("\n========== LIBRARY MANAGEMENT SYSTEM ==========");
        System.out.println("1. Add Book");
        System.out.println("2. Add Member");
        System.out.println("3. Issue Book");
        System.out.println("4. Return Book ");
        System.out.println("5. View All Books");
        System.out.println("6. Search Books");
        System.out.println("7. Sort Books");
        System.out.println("8. Reports");
        System.out.println("9. Export issued-books report");
        System.out.println("10. Recent activity");
        System.out.println("11. View All Members");
        System.out.println("0. Save and Exit");
        System.out.print("Choose an option: ");
    }
    public static void main(String[] args) {
        Library library = loadLibrary();
        boolean running = true;
        while (running) {
            menu();
            String choice = SC.nextLine().trim();
            switch (choice) {
                case "1": {
                    int id = readInt("Book ID: ");
                    String title = readText("Title: ");
                    String author = readText("Author: ");
                    String category = readText("Category: ");
                    double price = readDouble("Price (Rs.): ");
                    if (library.addBook(new Book(id, title, author, category, price)))
                        System.out.println("Book added.");
                    else
                        System.out.println("Book ID already exists.");
                    break;
                }
                case "2": {
                    int id = readInt("Member ID: ");
                    String name = readText("Member name: ");
                    if (library.addMember(new Member(id, name)))
                        System.out.println("Member registered.");
                    else
                        System.out.println("Member ID already exists.");
                    break;
                }
                case "3":
                    library.issueBook(readInt("Book ID: "), readInt("Member ID: "));
                    break;
                case "4":
                    library.returnBook(readInt("Book ID: "), readInt("Member ID: "));
                    break;
                case "5":
                    printBooks(library.books.getAll());
                    break;
                case "6":
                    printBooks(library.search(readText("Enter title, author or category: ")));
                    break;
                case "7":
                    System.out.println("1. Title 2. Price (high to low) 3. Author 4. ID");
                    printBooks(library.sortedBooks(readText("Sort option: ")));
                    break;
                case "8":
                    library.showReports();
                    break;
                case "9":
                    try {
                        library.exportIssuedReport();
                    } catch (IOException e) {
                        System.out.println("Report export failed: " + e.getMessage());
                    }
                    break;
                case "10":
                    library.showActivity();
                    break;
                case "11":
                    if (library.members.getAll().isEmpty())
                        System.out.println("No members registered.");
                    else
                        library.members.getAll().forEach(System.out::println);
                    break;
                case "0":
                    saveLibrary(library);
                    running = false;
                    System.out.println("Goodbye.");
                    break;
                default:
                    System.out.println("Invalid option. Please choose from the menu.");
            }
        }
        SC.close();
    }
}
