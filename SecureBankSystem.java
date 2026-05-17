import java.sql.*;
import java.util.Scanner;

public class SecureBankSystem {
    private static final String DB_URL = "jdbc:mysql://localhost:3306/BankDB";
    private static final String USER = "root"; 
    private static final String PASS = "MYSQL02"; 

    public static void main(String[] args) {
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS);
             Scanner scanner = new Scanner(System.in)) {
             
            boolean running = true;
            while (running) {
                System.out.println("\n=== SECURE BANKING CORE ===");
                System.out.println("1. View Account Balances");
                System.out.println("2. Execute Wire Transfer");
                System.out.println("3. Exit System");
                System.out.print("Select operation: ");
                
                int choice = scanner.nextInt();
                
                switch (choice) {
                    case 1:
                        viewBalances(conn);
                        break;
                    case 2:
                        handleTransfer(conn, scanner);
                        break;
                    case 3:
                        System.out.println("Terminating secure session...");
                        running = false;
                        break;
                    default:
                        System.out.println("Invalid selection.");
                }
            }
        } catch (SQLException e) {
            System.out.println("CRITICAL ERROR: Database offline.");
        }
    }

    private static void viewBalances(Connection conn) {
        String sql = "SELECT * FROM Accounts";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
             
            System.out.println("\n--- LEDGER BALANCES ---");
            System.out.printf("%-10s | %-15s | %-10s\n", "Account No", "Customer Name", "Balance");
            System.out.println("-------------------------------------------");
            
            while (rs.next()) {
                System.out.printf("%-10d | %-15s | RS.%-10.2f\n", 
                        rs.getInt("AccountNo"), rs.getString("CustomerName"), rs.getDouble("Balance"));
            }
        } catch (SQLException e) {
            System.out.println("ERROR: Could not retrieve ledger.");
        }
    }

    private static void handleTransfer(Connection conn, Scanner scanner) {
        System.out.print("Sender Account No: ");
        int sender = scanner.nextInt();
        System.out.print("Receiver Account No: ");
        int receiver = scanner.nextInt();
        System.out.print("Transfer Amount: ");
        double amount = scanner.nextDouble();

        String deductSQL = "UPDATE Accounts SET Balance = Balance - ? WHERE AccountNo = ? AND Balance >= ?";
        String addSQL = "UPDATE Accounts SET Balance = Balance + ? WHERE AccountNo = ?";

        try {
            // Initiate ACID Transaction Block
            conn.setAutoCommit(false); 

            try (PreparedStatement deductStmt = conn.prepareStatement(deductSQL);
                 PreparedStatement addStmt = conn.prepareStatement(addSQL)) {
                
                // 1. Attempt Deduction
                deductStmt.setDouble(1, amount);
                deductStmt.setInt(2, sender);
                deductStmt.setDouble(3, amount);
                int rowsDeducted = deductStmt.executeUpdate();

                // 2. Attempt Addition
                addStmt.setDouble(1, amount);
                addStmt.setInt(2, receiver);
                int rowsAdded = addStmt.executeUpdate();

                // 3. Verify and Commit
                if (rowsDeducted == 1 && rowsAdded == 1) {
                    conn.commit(); 
                    System.out.println("SUCCESS: Funds transferred securely.");
                } else {
                    conn.rollback(); 
                    System.out.println("DECLINED: Invalid account or insufficient funds.");
                }
            } catch (SQLException e) {
                conn.rollback(); 
                System.out.println("SYSTEM ERROR: Transaction aborted.");
            }
        } catch (SQLException e) {
            System.out.println("Database transaction error.");
        } finally {
            try {
                conn.setAutoCommit(true); // Always return connection to default state
            } catch (SQLException e) {
                System.out.println("Warning: Failed to reset auto-commit.");
            }
        }
    }
}