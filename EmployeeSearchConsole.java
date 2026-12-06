import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** Console menu for searching employees. HR Admin = full (edit) view, Employee = limited view-only. */
public final class EmployeeSearchConsole {
    private EmployeeSearchConsole() { }

    public static void run(Scanner scanner, Connection connection, UserRole role) {
        if (role != UserRole.HR_ADMIN && role != UserRole.EMPLOYEE) {
            System.out.println("Access denied. Please log in first.");
            return;
        }

        System.out.println("\n==== EMPLOYEE SEARCH ====");
        System.out.println("1) By employee ID");
        System.out.println("2) By name");
        System.out.println("3) By date of birth (yyyy-mm-dd)");
        System.out.println("4) By SSN");
        System.out.print("Search by: ");
        String choice = scanner.nextLine().trim();

        EmployeeSearchService service = new EmployeeSearchService(connection);
        try {
            List<EmployeeSearchService.EmployeeRecord> results;
            switch (choice) {
                case "1":
                    System.out.print("Enter employee ID: ");
                    int id;
                    try {
                        id = Integer.parseInt(scanner.nextLine().trim());
                    } catch (NumberFormatException ex) {
                        System.out.println("Invalid employee ID. Enter a whole number.");
                        return;
                    }
                    results = service.searchByEmpId(id);
                    break;
                case "2":
                    System.out.print("Enter name (first, last, or both): ");
                    String name = scanner.nextLine().trim();
                    if (name.isEmpty()) {
                        System.out.println("Name cannot be empty.");
                        return;
                    }
                    results = service.searchByName(name);
                    break;
                case "3":
                    System.out.print("Enter date of birth (yyyy-mm-dd): ");
                    Date dob;
                    try {
                        dob = Date.valueOf(scanner.nextLine().trim());
                    } catch (IllegalArgumentException ex) {
                        System.out.println("Invalid date. Use the format yyyy-mm-dd.");
                        return;
                    }
                    results = service.searchByDob(dob);
                    break;
                case "4":
                    System.out.print("Enter SSN: ");
                    String ssn = scanner.nextLine().trim();
                    if (ssn.replaceAll("[^0-9]", "").length() != 9) {
                        System.out.println("Invalid SSN. Enter 9 digits.");
                        return;
                    }
                    results = service.searchBySsn(ssn);
                    break;
                default:
                    System.out.println("Invalid option.");
                    return;
            }

            if (results.isEmpty()) {
                System.out.println("No matching employees found.");
                return;
            }
            System.out.println("\n" + results.size() + " result(s):");
            for (EmployeeSearchService.EmployeeRecord r : results) {
                print(r, role);
            }
            if (role == UserRole.HR_ADMIN) {
                EmployeeUpdateConsole.run(scanner, connection, role, results);
            }
        } catch (SQLException ex) {
            System.out.println("Search failed.");
            System.err.println("Database error: " + ex.getMessage());
        }
    }

    private static final String BAR = "==================================================";

    private static void row(String label, String value) {
        System.out.println(String.format("  %-14s %s", label + ":", value));
    }

    private static void print(EmployeeSearchService.EmployeeRecord r, UserRole role) {
        System.out.println("\n" + BAR);
        System.out.println(" #" + r.empID + "  " + r.firstName + " " + r.lastName);
        System.out.println(BAR);

        System.out.println(" EMPLOYMENT");
        row("Email", r.email);
        row("Hire date", String.valueOf(r.hireDate));
        if (role == UserRole.HR_ADMIN) {
            row("Job titles", nz(r.jobTitles));
            row("Divisions", nz(r.divisions));
            row("Salary", "$" + String.format("%,.2f", r.salary));
        }

        System.out.println("\n PERSONAL");
        row("Date of birth", String.valueOf(r.dob));
        row("Phone", nz(r.mobilePhone));
        row("Address", nz(r.street) + ", " + nz(r.city) + ", " + nz(r.state) + " " + nz(r.zip));
        row("Emergency", nz(r.emergencyContactName) + " (" + nz(r.emergencyContactMobile) + ")");
        row("SSN", role == UserRole.HR_ADMIN ? nz(r.ssn) : mask(r.ssn));
    }

    private static String nz(String s) { return s == null ? "N/A" : s; }

    private static String mask(String ssn) {
        if (ssn == null) return "N/A";
        String digits = ssn.replaceAll("[^0-9]", "");
        return digits.length() < 4 ? "***" : "***-**-" + digits.substring(digits.length() - 4);
    }
}