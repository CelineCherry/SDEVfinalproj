import java.sql.*;
import java.util.Scanner;
import reports.Reports;

public class Main {
    static UserRole user_role = UserRole.GUEST; // start the user as a guest
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        String inp = "";

        // Add new 
        while (!inp.equals("exit")) {
            System.out.println("");
            System.out.println("Welcome to the Employee Managment System. Enter keywords to do commands.");
            
            System.out.print("Logged in as: ");

            switch (user_role) {
                case UserRole.EMPLOYEE:
                    System.out.println("Employee");
                    break;
                
                case UserRole.HR_ADMIN:
                    System.out.println("HR Admin");
                    break;
            
                default:
                    System.out.println("Guest");
                    break;
            }

            System.out.println("");

            System.out.println("\tlogin - Login as an employee or HR head. Selecting this when logged in will log you out first.");
            System.out.println("\treports - Sign in and run payroll reports.");
            System.out.println("\texit - Exit program.");
            System.out.println("\tsearch - Search for employees.");
            System.out.println("\tadd - Add a new employee (HR Admin).");
            System.out.println("\tupdate - Update an employee (HR Admin).");
            System.out.println("\tdelete - Delete an employee (HR Admin).");

            inp = scanner.nextLine().toLowerCase();

            switch (inp) {
                case "login":
                    login(scanner);
                    break;

                case "reports":
                    runReportsMenu(scanner);
                    break;

                case "search":
                    runSearch(scanner);
                    break;

                case "add":
                    runAdd(scanner);
                    break;

                case "update":
                    if (requireHrAdmin()) {
                        runSearch(scanner);
                    }
                    break;

                case "delete":
                    if (requireHrAdmin()) {
                        runDelete(scanner);
                    }
                    break;

                case "exit":
                    break;
                    
                default:
                    System.out.println("Keyword not recognized. Please retype.");
                    break;
            }
        }   
        System.out.println("exited loop");
    }
    // login system

    static void login(Scanner scanner){ // ask user for a username and password
        // logout user
        user_role = UserRole.GUEST;
        String inp = "";

        System.out.println("Enter your username, or type logout to be reset to Guest.");

        inp = scanner.nextLine().toLowerCase();
        
        System.out.println(inp);


        // sign in as an employee: username = "employee"
        // HR sign in: username = "hr"
        
        switch (inp) {
            case "employee":
                // mock request password
                System.out.println("Signing in as Employee. Please enter a password.");
                inp = scanner.nextLine().toLowerCase();
                user_role = UserRole.EMPLOYEE;
                System.out.println("Now logged in as Employee.");
            break;
            case "hr":
                // mock request password
                System.out.println("Signing in as HR Admin. Please enter a password.");
                inp = scanner.nextLine().toLowerCase();
                user_role = UserRole.HR_ADMIN;
                System.out.println("Now logged in as HR Admin.");
            break;
            case "logout":
               System.out.println("Logging out.");
            break;
            default:
                System.out.println("Error: Username not recognized. Defaulting to Guest.");
            break;
        }
    }

    static void runSearch(Scanner scanner){
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            EmployeeSearchConsole.run(scanner, connection, user_role);
        } catch (SQLException e) {
            System.out.println("Could not connect: " + e.getMessage());
        }
    }

    static void runAdd(Scanner scanner){
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            EmployeeInsertConsole.run(scanner, connection, user_role);
        } catch (SQLException e) {
            System.out.println("Could not connect: " + e.getMessage());
        }
    }

    private static void runDelete(Scanner scanner) {
        try (Connection connection = DriverManager.getConnection(URL, USER, PASSWORD)) {
            DeleteEmployeeConsole.run(scanner, connection, user_role);
        } catch (SQLException e) {
            System.out.println("Could not connect: " + e.getMessage());
        }
    }

    private static boolean requireHrAdmin() {
        if (user_role == UserRole.HR_ADMIN) {
            return true;
        }
        System.out.println("Access denied. HR Administrator privileges are required.");
        return false;
    }

    static Boolean confirmRole(UserRole role_to_check){
        return (user_role == role_to_check);
    }


    static void authenticate(){
        // user types either MANAGER or [employee name] and enters password "password"
        System.out.println("authentication would go here");
    }


    // ---- Payroll reports 

    static final String URL = Env.get("DB_URL");
    static final String USER = Env.get("DB_USER");
    static final String PASSWORD = Env.get("DB_PASSWORD");

    /** Sign in by employee ID, then dispatch the requested payroll report. */
    static void runReportsMenu(Scanner keyboard) {
        if (!configComplete()) {
            return;
        }
        System.out.print("Enter your employee ID: ");
        int userId = keyboard.nextInt();
        keyboard.nextLine();

        String role = getUserRole(userId, URL, USER, PASSWORD);
        if (role == null) {
            System.out.println("\n\n****ERROR**** Employee ID " + userId + " is not authorized\n\n");
            return;
        }
        System.out.println("\nSigned in as employee " + userId + "  [role: " + role + "]");

        while (true) {
            System.out.println("\n==== PAYROLL REPORTS ====");
            System.out.println("1) My pay statement history ................ [employee]");
            System.out.println("2) Total pay for month by job title ........ [HR admin]");
            System.out.println("3) Total pay for month by division ......... [HR admin]");
            System.out.println("4) New employee hires within a date range .. [all employees]");
            System.out.println("5) All employees grouped by job title ...... [HR admin]");
            System.out.println("0) Exit");
            System.out.print("Choose a report: ");

            String choice = keyboard.nextLine().trim();
            switch (choice) {
                case "1": Reports.Reports("paystub",          userId, role, URL, USER, PASSWORD, keyboard); break;
                case "2": Reports.Reports("paybytitle",       userId, role, URL, USER, PASSWORD, keyboard); break;
                case "3": Reports.Reports("paybydivision",    userId, role, URL, USER, PASSWORD, keyboard); break;
                case "4": Reports.Reports("newhires",         userId, role, URL, USER, PASSWORD, keyboard); break;
                case "5": Reports.Reports("employeesbytitle", userId, role, URL, USER, PASSWORD, keyboard); break;
                case "0": System.out.println("Goodbye."); return;
                default:  System.out.println("\n\n****ERROR**** Invalid report requested\n\n");
            }
        }
    }

    private static boolean configComplete() {
        boolean complete = true;
        if (isBlank(URL)) {
            System.out.println("ERROR: DB_URL is not set.");
            complete = false;
        }
        if (isBlank(USER)) {
            System.out.println("ERROR: DB_USER is not set.");
            complete = false;
        }
        if (isBlank(PASSWORD)) {
            System.out.println("ERROR: DB_PASSWORD is not set.");
            complete = false;
        }
        if (!complete) {
            System.out.println("Set these values in .env (see .env.example) or as environment variables.");
        }
        return complete;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    public static String getUserRole(int userId, String url, String user, String password) {
        String sqlcommand = "SELECT role FROM user_roles WHERE empID = ?";
        String role = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection myConn = DriverManager.getConnection(url, user, password);
                 PreparedStatement myStmt = myConn.prepareStatement(sqlcommand)) {
                myStmt.setInt(1, userId);
                try (ResultSet myRS = myStmt.executeQuery()) {
                    if (myRS.next()) {
                        role = myRS.getString("role");
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR " + e.getLocalizedMessage());
        }
        return role;
    }
}
