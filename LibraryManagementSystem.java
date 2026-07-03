import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryManagementSystem {
    private static final String BOOKS_FILE = "books.txt";
    private static final String MEMBERS_FILE = "members.txt";
    private static final String TRANSACTIONS_FILE = "transactions.txt";
    private static final int FINE_PER_DAY = 10;

    static class Book {
        String id;
        String title;
        String author;
        int totalCopies;
        int availableCopies;

        Book(String id, String title, String author, int totalCopies) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.totalCopies = totalCopies;
            this.availableCopies = totalCopies;
        }

        @Override
        public String toString() {
            return String.format("%s | %s | %s | total=%d | available=%d", id, title, author, totalCopies, availableCopies);
        }
    }

    static class Member {
        String id;
        String name;
        String phone;

        Member(String id, String name, String phone) {
            this.id = id;
            this.name = name;
            this.phone = phone;
        }

        @Override
        public String toString() {
            return String.format("%s | %s | %s", id, name, phone);
        }
    }

    static class Transaction {
        String bookId;
        String memberId;
        LocalDate issueDate;
        LocalDate dueDate;
        LocalDate returnDate;

        Transaction(String bookId, String memberId, LocalDate issueDate, LocalDate dueDate) {
            this.bookId = bookId;
            this.memberId = memberId;
            this.issueDate = issueDate;
            this.dueDate = dueDate;
        }

        @Override
        public String toString() {
            return String.format("Book:%s Member:%s Issue:%s Due:%s Return:%s",
                    bookId,
                    memberId,
                    issueDate,
                    dueDate,
                    returnDate == null ? "Not returned" : returnDate.toString());
        }
    }

    private final Map<String, Book> books = new LinkedHashMap<>();
    private final Map<String, Member> members = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public LibraryManagementSystem() {
        loadData();
    }

    public void addBook(Scanner scanner) {
        System.out.print("Enter book ID: ");
        String id = scanner.nextLine().trim();
        if (books.containsKey(id)) {
            System.out.println("Book with this ID already exists.");
            return;
        }

        System.out.print("Enter title: ");
        String title = scanner.nextLine().trim();
        System.out.print("Enter author: ");
        String author = scanner.nextLine().trim();
        System.out.print("Enter number of copies: ");
        int copies = readInt(scanner, 1, Integer.MAX_VALUE);

        Book book = new Book(id, title, author, copies);
        books.put(id, book);
        System.out.println("Book added: " + book);
    }

    public void addMember(Scanner scanner) {
        System.out.print("Enter member ID: ");
        String id = scanner.nextLine().trim();
        if (members.containsKey(id)) {
            System.out.println("Member with this ID already exists.");
            return;
        }

        System.out.print("Enter name: ");
        String name = scanner.nextLine().trim();
        System.out.print("Enter phone: ");
        String phone = scanner.nextLine().trim();

        Member member = new Member(id, name, phone);
        members.put(id, member);
        System.out.println("Member added: " + member);
    }

    public void issueBook(Scanner scanner) {
        System.out.print("Book ID to issue: ");
        String bookId = scanner.nextLine().trim();
        Book book = books.get(bookId);
        if (book == null) {
            System.out.println("Book not found.");
            return;
        }
        if (book.availableCopies <= 0) {
            System.out.println("No available copies to issue.");
            return;
        }

        System.out.print("Member ID: ");
        String memberId = scanner.nextLine().trim();
        Member member = members.get(memberId);
        if (member == null) {
            System.out.println("Member not found.");
            return;
        }

        System.out.print("Issue period (days): ");
        int days = readInt(scanner, 1, 365);
        LocalDate today = LocalDate.now();
        LocalDate dueDate = today.plusDays(days);

        book.availableCopies--;
        Transaction txn = new Transaction(bookId, memberId, today, dueDate);
        transactions.add(txn);

        System.out.println("Book issued successfully. Due date: " + dueDate);
    }

    public void returnBook(Scanner scanner) {
        System.out.print("Book ID to return: ");
        String bookId = scanner.nextLine().trim();
        System.out.print("Member ID: ");
        String memberId = scanner.nextLine().trim();

        Optional<Transaction> op = transactions.stream()
                .filter(t -> t.bookId.equals(bookId) && t.memberId.equals(memberId) && t.returnDate == null)
                .findFirst();

        if (op.isEmpty()) {
            System.out.println("No matching issued transaction found.");
            return;
        }

        Transaction txn = op.get();
        txn.returnDate = LocalDate.now();

        Book book = books.get(bookId);
        if (book != null) {
            book.availableCopies++;
        }

        int fine = 0;
        if (txn.returnDate.isAfter(txn.dueDate)) {
            long daysOverdue = Duration.between(txn.dueDate.atStartOfDay(), txn.returnDate.atStartOfDay()).toDays();
            fine = (int) (daysOverdue * FINE_PER_DAY);
        }

        System.out.println("Book returned successfully. Fine = " + fine + " currency units.");
    }

    public void listBooks() {
        if (books.isEmpty()) {
            System.out.println("No books added yet.");
            return;
        }
        System.out.println("Books:");
        books.values().forEach(System.out::println);
    }

    public void listMembers() {
        if (members.isEmpty()) {
            System.out.println("No members added yet.");
            return;
        }
        System.out.println("Members:");
        members.values().forEach(System.out::println);
    }

    public void listTransactions() {
        if (transactions.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        System.out.println("Transactions:");
        transactions.forEach(System.out::println);
    }

    private static int readInt(Scanner scanner, int min, int max) {
        while (true) {
            try {
                String line = scanner.nextLine().trim();
                int value = Integer.parseInt(line);
                if (value < min || value > max) {
                    System.out.println("Enter value between " + min + " and " + max + ":");
                    continue;
                }
                return value;
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number, try again:");
            }
        }
    }

    private void saveData() {
        try {
            saveBooks();
            saveMembers();
            saveTransactions();
            System.out.println("Data saved successfully.");
        } catch (IOException e) {
            System.err.println("Failed to save data: " + e.getMessage());
        }
    }

    private void loadData() {
        try {
            loadBooks();
            loadMembers();
            loadTransactions();
            System.out.println("Data loaded successfully.");
        } catch (IOException e) {
            System.out.println("No previous data found, starting fresh.");
        }
    }

    private void saveBooks() throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(Path.of(BOOKS_FILE))) {
            for (Book book : books.values()) {
                w.write(String.join("|", book.id, book.title, book.author,
                        String.valueOf(book.totalCopies), String.valueOf(book.availableCopies)));
                w.newLine();
            }
        }
    }

    private void saveMembers() throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(Path.of(MEMBERS_FILE))) {
            for (Member m : members.values()) {
                w.write(String.join("|", m.id, m.name, m.phone));
                w.newLine();
            }
        }
    }

    private void saveTransactions() throws IOException {
        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        try (BufferedWriter w = Files.newBufferedWriter(Path.of(TRANSACTIONS_FILE))) {
            for (Transaction t : transactions) {
                w.write(String.join("|",
                        t.bookId,
                        t.memberId,
                        t.issueDate.format(fmt),
                        t.dueDate.format(fmt),
                        t.returnDate == null ? "" : t.returnDate.format(fmt)));
                w.newLine();
            }
        }
    }

    private void loadBooks() throws IOException {
        Path path = Path.of(BOOKS_FILE);
        if (!Files.exists(path)) return;

        for (String line : Files.readAllLines(path)) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|");
            if (parts.length != 5) continue;
            Book b = new Book(parts[0], parts[1], parts[2], Integer.parseInt(parts[3]));
            b.availableCopies = Integer.parseInt(parts[4]);
            books.put(b.id, b);
        }
    }

    private void loadMembers() throws IOException {
        Path path = Path.of(MEMBERS_FILE);
        if (!Files.exists(path)) return;

        for (String line : Files.readAllLines(path)) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|");
            if (parts.length != 3) continue;
            members.put(parts[0], new Member(parts[0], parts[1], parts[2]));
        }
    }

    private void loadTransactions() throws IOException {
        Path path = Path.of(TRANSACTIONS_FILE);
        if (!Files.exists(path)) return;

        DateTimeFormatter fmt = DateTimeFormatter.ISO_LOCAL_DATE;
        for (String line : Files.readAllLines(path)) {
            if (line.isBlank()) continue;
            String[] parts = line.split("\\|");
            if (parts.length < 5) continue;
            Transaction t = new Transaction(parts[0], parts[1], LocalDate.parse(parts[2], fmt), LocalDate.parse(parts[3], fmt));
            t.returnDate = parts[4].isEmpty() ? null : LocalDate.parse(parts[4], fmt);
            transactions.add(t);
        }
    }

    private void showMenu() {
        System.out.println("\n=== Library Management System ===");
        System.out.println("1. Add Book");
        System.out.println("2. Add Member");
        System.out.println("3. Issue Book");
        System.out.println("4. Return Book");
        System.out.println("5. List Books");
        System.out.println("6. List Members");
        System.out.println("7. List Transactions");
        System.out.println("8. Exit");
        System.out.print("Select option: ");
    }

    public void run() {
        Scanner scanner = new Scanner(System.in);
        while (true) {
            showMenu();
            String input = scanner.nextLine().trim();
            switch (input) {
                case "1" -> addBook(scanner);
                case "2" -> addMember(scanner);
                case "3" -> issueBook(scanner);
                case "4" -> returnBook(scanner);
                case "5" -> listBooks();
                case "6" -> listMembers();
                case "7" -> listTransactions();
                case "8" -> {
                    saveData();
                    System.out.println("Goodbye!");
                    return;
                }
                default -> System.out.println("Invalid option. Try again.");
            }
        }
    }

    public static void main(String[] args) {
        LibraryManagementSystem app = new LibraryManagementSystem();
        app.run();
    }
}
