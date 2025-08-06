import java.sql.*;
import java.util.Scanner;

class Account {
    private int accountNumber;
    private String username;
    private String password;
    private double balance;

    public Account(int accountNumber, String username, String password, double balance) {
        this.accountNumber = accountNumber;
        this.username = username;
        this.password = password;
        this.balance = balance;
    }

    public int getAccountNumber() { return accountNumber; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }
}

class Transaction {
    private int id;
    private int accountNumber;
    private String type;
    private double amount;
    private String date;

    public Transaction(int id, int accountNumber, String type, double amount, String date) {
        this.id = id;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.date = date;
    }

    public int getId() { return id; }
    public int getAccountNumber() { return accountNumber; }
    public String getType() { return type; }
    public double getAmount() { return amount; }
    public String getDate() { return date; }
}

class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/bankdb";
    private static final String USER = "root";
    private static final String PASSWORD = "Prithivi@1214";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

class BankService {
    private Scanner scanner;

    public BankService(Scanner scanner) {
        this.scanner = scanner;
    }

    public void run() {
        while (true) {
            System.out.println("\n===== Welcome to the Banking System =====");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");
            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline

            switch (choice) {
                case 1 -> register();
                case 2 -> login();
                case 3 -> {
                    System.out.println("Thank you for using the system!");
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    private void register() {
        try (Connection conn = DBConnection.getConnection()) {
            System.out.print("Enter username: ");
            String username = scanner.nextLine();
            System.out.print("Enter password: ");
            String password = scanner.nextLine();
            System.out.print("Enter initial deposit: ");
            double balance = scanner.nextDouble();

            String sql = "INSERT INTO accounts (username, password, balance) VALUES (?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setDouble(3, balance);
            stmt.executeUpdate();

            System.out.println("Account registered successfully!");
        } catch (SQLException e) {
            System.out.println("Registration error: " + e.getMessage());
        }
    }

    private void login() {
        try (Connection conn = DBConnection.getConnection()) {
            System.out.print("Enter username: ");
            String username = scanner.nextLine();
            System.out.print("Enter password: ");
            String password = scanner.nextLine();

            String sql = "SELECT * FROM accounts WHERE username = ? AND password = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int accNum = rs.getInt("account_number");
                double balance = rs.getDouble("balance");
                System.out.println("Login successful!");
                accountMenu(accNum, balance);
            } else {
                System.out.println("Invalid credentials.");
            }
        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
        }
    }

    private void accountMenu(int accountNumber, double balance) {
        while (true) {
            System.out.println("\n--- Account Menu ---");
            System.out.println("1. View Balance");
            System.out.println("2. Deposit");
            System.out.println("3. Withdraw");
            System.out.println("4. View Transaction History");
            System.out.println("5. Logout");
            System.out.print("Enter your choice: ");
            int choice = scanner.nextInt();

            switch (choice) {
                case 1 -> System.out.println("Current Balance: " + getBalance(accountNumber));
                case 2 -> deposit(accountNumber);
                case 3 -> withdraw(accountNumber);
                case 4 -> viewTransactionHistory(accountNumber);
                case 5 -> {
                    System.out.println("Logged out.");
                    return;
                }
                default -> System.out.println("Invalid choice!");
            }
        }
    }

    private double getBalance(int accountNumber) {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT balance FROM accounts WHERE account_number = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, accountNumber);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("balance");
            }
        } catch (SQLException e) {
            System.out.println("Error fetching balance: " + e.getMessage());
        }
        return 0.0;
    }

    private void deposit(int accountNumber) {
        System.out.print("Enter deposit amount: ");
        double amount = scanner.nextDouble();
        if (amount <= 0) {
            System.out.println("Invalid amount.");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            String updateSQL = "UPDATE accounts SET balance = balance + ? WHERE account_number = ?";
            PreparedStatement updateStmt = conn.prepareStatement(updateSQL);
            updateStmt.setDouble(1, amount);
            updateStmt.setInt(2, accountNumber);
            updateStmt.executeUpdate();

            String insertSQL = "INSERT INTO transactions (account_number, type, amount) VALUES (?, 'deposit', ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertSQL);
            insertStmt.setInt(1, accountNumber);
            insertStmt.setDouble(2, amount);
            insertStmt.executeUpdate();

            conn.commit();
            System.out.println("Deposit successful!");
        } catch (SQLException e) {
            System.out.println("Deposit error: " + e.getMessage());
        }
    }

    private void withdraw(int accountNumber) {
        System.out.print("Enter withdrawal amount: ");
        double amount = scanner.nextDouble();
        double currentBalance = getBalance(accountNumber);

        if (amount <= 0 || amount > currentBalance) {
            System.out.println("Invalid amount or insufficient balance.");
            return;
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            String updateSQL = "UPDATE accounts SET balance = balance - ? WHERE account_number = ?";
            PreparedStatement updateStmt = conn.prepareStatement(updateSQL);
            updateStmt.setDouble(1, amount);
            updateStmt.setInt(2, accountNumber);
            updateStmt.executeUpdate();

            String insertSQL = "INSERT INTO transactions (account_number, type, amount) VALUES (?, 'withdrawal', ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertSQL);
            insertStmt.setInt(1, accountNumber);
            insertStmt.setDouble(2, amount);
            insertStmt.executeUpdate();

            conn.commit();
            System.out.println("Withdrawal successful!");
        } catch (SQLException e) {
            System.out.println("Withdrawal error: " + e.getMessage());
        }
    }

    private void viewTransactionHistory(int accountNumber) {
        try (Connection conn = DBConnection.getConnection()) {
            String sql = "SELECT * FROM transactions WHERE account_number = ? ORDER BY date DESC";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, accountNumber);
            ResultSet rs = stmt.executeQuery();

            System.out.println("\n--- Transaction History ---");
            while (rs.next()) {
                int id = rs.getInt("id");
                String type = rs.getString("type");
                double amount = rs.getDouble("amount");
                String date = rs.getString("date");
                System.out.println(id + " | " + type + " | " + amount + " | " + date);
            }
        } catch (SQLException e) {
            System.out.println("Error fetching history: " + e.getMessage());
        }
    }
}

public class BankSystem {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        BankService service = new BankService(scanner);
        service.run();
    }
}