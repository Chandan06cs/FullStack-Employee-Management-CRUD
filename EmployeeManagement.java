import java.io.Console;
import java.sql.*;
import java.util.Scanner;

public class EmployeeManagement {

    private static final String DEFAULT_HOST = "localhost";
    private static final String DEFAULT_PORT = "3306";
    private static final String DB_NAME = "employee_management";
    private static final String TABLE_NAME = "employees";

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("==================================================");
        System.out.println("        EMPLOYEE MANAGEMENT SYSTEM (JDBC)         ");
        System.out.println("==================================================");
        System.out.println("Please enter your MySQL Database credentials to connect:");

        System.out.print("MySQL Host [" + DEFAULT_HOST + "]: ");
        String host = scanner.nextLine().trim();
        if (host.isEmpty()) {
            host = DEFAULT_HOST;
        }

        System.out.print("MySQL Port [" + DEFAULT_PORT + "]: ");
        String port = scanner.nextLine().trim();
        if (port.isEmpty()) {
            port = DEFAULT_PORT;
        }

        System.out.print("MySQL Username [root]: ");
        String username = scanner.nextLine().trim();
        if (username.isEmpty()) {
            username = "root";
        }

        System.out.print("MySQL Password: ");
        String password = scanner.nextLine();

        Connection conn = null;
        try {
            // Load Driver explicitly
            Class.forName("com.mysql.cj.jdbc.Driver");

            // Step 1: Connect to server without database to bootstrap it
            String bootstrapUrl = "jdbc:mysql://" + host + ":" + port + "/?useSSL=false&allowPublicKeyRetrieval=true";
            System.out.println("\nConnecting to MySQL Server at " + host + ":" + port + "...");
            
            try (Connection bootstrapConn = DriverManager.getConnection(bootstrapUrl, username, password);
                 Statement stmt = bootstrapConn.createStatement()) {
                
                System.out.println("Creating database '" + DB_NAME + "' if it doesn't exist...");
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME);
            }

            // Step 2: Connect directly to the bootstrapped database
            String dbUrl = "jdbc:mysql://" + host + ":" + port + "/" + DB_NAME + "?useSSL=false&allowPublicKeyRetrieval=true";
            conn = DriverManager.getConnection(dbUrl, username, password);
            System.out.println("Connected to database '" + DB_NAME + "' successfully!");

            // Step 3: Bootstrap table
            bootstrapTable(conn);

            // Step 4: Run Application loop
            runMenu(conn, scanner);

        } catch (ClassNotFoundException e) {
            System.err.println("\n[ERROR] MySQL Connector/J JDBC Driver not found in classpath.");
            System.err.println("Make sure to run compilation and execution with the connector JAR specified in the classpath.");
        } catch (SQLException e) {
            System.err.println("\n[ERROR] Database Error: " + e.getMessage());
            System.err.println("Please check your MySQL server status and credentials, and try again.");
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                    System.out.println("\nDatabase connection closed. Goodbye!");
                } catch (SQLException e) {
                    System.err.println("Error closing connection: " + e.getMessage());
                }
            }
            scanner.close();
        }
    }

    private static void bootstrapTable(Connection conn) throws SQLException {
        String createTableSql = "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " (" +
                "id INT PRIMARY KEY, " +
                "name VARCHAR(100) NOT NULL, " +
                "department VARCHAR(100) NOT NULL, " +
                "salary DOUBLE NOT NULL" +
                ")";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(createTableSql);
            System.out.println("Table '" + TABLE_NAME + "' initialized and ready.");
        }
    }

    private static void runMenu(Connection conn, Scanner scanner) {
        while (true) {
            System.out.println("\n==================================================");
            System.out.println("                    MAIN MENU                     ");
            System.out.println("==================================================");
            System.out.println("1) Add New Employee");
            System.out.println("2) Update Employee Details");
            System.out.println("3) Delete Employee");
            System.out.println("4) Display All Employees");
            System.out.println("5) Exit");
            System.out.print("Select an option (1-5): ");

            String choice = scanner.nextLine().trim();
            System.out.println();

            switch (choice) {
                case "1":
                    addEmployee(conn, scanner);
                    break;
                case "2":
                    updateEmployee(conn, scanner);
                    break;
                case "3":
                    deleteEmployee(conn, scanner);
                    break;
                case "4":
                    displayAllEmployees(conn);
                    break;
                case "5":
                    return;
                default:
                    System.out.println("[WARNING] Invalid option selected. Please enter a number between 1 and 5.");
            }
        }
    }

    private static void addEmployee(Connection conn, Scanner scanner) {
        System.out.println("--- Add New Employee ---");
        
        int id = readIntInput(scanner, "Enter Employee ID: ");
        if (employeeExists(conn, id)) {
            System.out.println("[ERROR] Employee with ID " + id + " already exists. Operation aborted.");
            return;
        }

        System.out.print("Enter Employee Name: ");
        String name = scanner.nextLine().trim();
        while (name.isEmpty()) {
            System.out.print("[WARNING] Name cannot be empty. Enter Name: ");
            name = scanner.nextLine().trim();
        }

        System.out.print("Enter Department: ");
        String department = scanner.nextLine().trim();
        while (department.isEmpty()) {
            System.out.print("[WARNING] Department cannot be empty. Enter Department: ");
            department = scanner.nextLine().trim();
        }

        double salary = readDoubleInput(scanner, "Enter Salary: ");

        String sql = "INSERT INTO " + TABLE_NAME + " (id, name, department, salary) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setString(2, name);
            pstmt.setString(3, department);
            pstmt.setDouble(4, salary);

            int rowsInserted = pstmt.executeUpdate();
            if (rowsInserted > 0) {
                System.out.println("[SUCCESS] Employee added successfully!");
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to add employee: " + e.getMessage());
        }
    }

    private static void updateEmployee(Connection conn, Scanner scanner) {
        System.out.println("--- Update Employee Details ---");
        
        int id = readIntInput(scanner, "Enter Employee ID to Update: ");
        if (!employeeExists(conn, id)) {
            System.out.println("[ERROR] Employee with ID " + id + " not found.");
            return;
        }

        // Retrieve current employee details
        String selectSql = "SELECT name, department, salary FROM " + TABLE_NAME + " WHERE id = ?";
        String currentName = "";
        String currentDept = "";
        double currentSalary = 0.0;
        try (PreparedStatement pstmt = conn.prepareStatement(selectSql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    currentName = rs.getString("name");
                    currentDept = rs.getString("department");
                    currentSalary = rs.getDouble("salary");
                }
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to fetch current details: " + e.getMessage());
            return;
        }

        System.out.println("Current details -> Name: " + currentName + " | Department: " + currentDept + " | Salary: " + currentSalary);
        System.out.println("Leave input blank to keep the current value.");

        System.out.print("Enter New Name [" + currentName + "]: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) {
            name = currentName;
        }

        System.out.print("Enter New Department [" + currentDept + "]: ");
        String department = scanner.nextLine().trim();
        if (department.isEmpty()) {
            department = currentDept;
        }

        System.out.print("Enter New Salary [" + currentSalary + "]: ");
        String salaryStr = scanner.nextLine().trim();
        double salary = currentSalary;
        if (!salaryStr.isEmpty()) {
            try {
                salary = Double.parseDouble(salaryStr);
                while (salary < 0) {
                    System.out.print("[WARNING] Salary cannot be negative. Enter New Salary: ");
                    salary = Double.parseDouble(scanner.nextLine().trim());
                }
            } catch (NumberFormatException e) {
                System.out.println("[WARNING] Invalid format. Keeping current salary value of " + currentSalary);
            }
        }

        String updateSql = "UPDATE " + TABLE_NAME + " SET name = ?, department = ?, salary = ? WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
            pstmt.setString(1, name);
            pstmt.setString(2, department);
            pstmt.setDouble(3, salary);
            pstmt.setInt(4, id);

            int rowsUpdated = pstmt.executeUpdate();
            if (rowsUpdated > 0) {
                System.out.println("[SUCCESS] Employee details updated successfully!");
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to update employee: " + e.getMessage());
        }
    }

    private static void deleteEmployee(Connection conn, Scanner scanner) {
        System.out.println("--- Delete Employee ---");
        
        int id = readIntInput(scanner, "Enter Employee ID to Delete: ");
        if (!employeeExists(conn, id)) {
            System.out.println("[ERROR] Employee with ID " + id + " not found.");
            return;
        }

        System.out.print("Are you sure you want to delete employee with ID " + id + "? (yes/no): ");
        String confirm = scanner.nextLine().trim().toLowerCase();
        if (!confirm.equals("yes") && !confirm.equals("y")) {
            System.out.println("Delete operation cancelled.");
            return;
        }

        String sql = "DELETE FROM " + TABLE_NAME + " WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            int rowsDeleted = pstmt.executeUpdate();
            if (rowsDeleted > 0) {
                System.out.println("[SUCCESS] Employee deleted successfully!");
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to delete employee: " + e.getMessage());
        }
    }

    private static void displayAllEmployees(Connection conn) {
        System.out.println("--- All Employees ---");
        String sql = "SELECT id, name, department, salary FROM " + TABLE_NAME;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // Formatted Tabular Output
            System.out.println("+------+----------------------+----------------------+------------+");
            System.out.printf("| %-4s | %-20s | %-20s | %-10s |\n", "ID", "Name", "Department", "Salary");
            System.out.println("+------+----------------------+----------------------+------------+");

            boolean hasData = false;
            while (rs.next()) {
                hasData = true;
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String department = rs.getString("department");
                double salary = rs.getDouble("salary");
                System.out.printf("| %-4d | %-20s | %-20s | %-10.2f |\n", id, name, department, salary);
            }

            if (!hasData) {
                System.out.printf("| %-61s |\n", "No records found in the database.");
            }
            System.out.println("+------+----------------------+----------------------+------------+");

        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to retrieve employee data: " + e.getMessage());
        }
    }

    private static boolean employeeExists(Connection conn, int id) {
        String sql = "SELECT 1 FROM " + TABLE_NAME + " WHERE id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private static int readIntInput(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value < 0) {
                    System.out.println("[WARNING] ID must be a non-negative integer.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("[WARNING] Invalid format. Please enter an integer.");
            }
        }
    }

    private static double readDoubleInput(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                double value = Double.parseDouble(input);
                if (value < 0) {
                    System.out.println("[WARNING] Salary must be non-negative.");
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("[WARNING] Invalid format. Please enter a double value.");
            }
        }
    }
}
