import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/** Console menu for adding a new employee (HR Admin only). Type "cancel" at any prompt to stop. */
public final class EmployeeInsertConsole {
    private EmployeeInsertConsole() { }

    private static final class CancelException extends RuntimeException { }

    public static void run(Scanner scanner, Connection connection, UserRole role) {
        if (role != UserRole.HR_ADMIN) {
            System.out.println("Access denied. HR Administrator privileges are required.");
            return;
        }

        EmployeeInsertService service = new EmployeeInsertService(connection);
        System.out.println("\n==== ADD NEW EMPLOYEE ====");
        System.out.println("(Employee ID is generated automatically. Type 'cancel' at any prompt to stop.)");

        try {
            EmployeeInsertService.NewEmployee e = new EmployeeInsertService.NewEmployee();

            section("Step 1 of 4: Basic information");
            e.firstName = askText(scanner, "First name: ", 65, true);
            e.lastName  = askText(scanner, "Last name: ", 65, true);
            e.email     = askEmail(scanner);
            e.hireDate  = askDate(scanner, "Hire date (yyyy-mm-dd): ");
            e.dob       = askDate(scanner, "Date of birth (yyyy-mm-dd): ");
            e.salary    = askSalary(scanner);
            e.ssn       = askSsn(scanner, service);

            section("Step 2 of 4: Address");
            e.street = askText(scanner, "Street address: ", 150, true);
            e.city   = askText(scanner, "City: ", 100, true);
            e.state  = askState(scanner);
            e.zip    = askZip(scanner);

            section("Step 3 of 4: Division and job title");
            EmployeeInsertService.Option division = askChoice(scanner,
                    "What division is assigned:", service.listDivisions());
            e.divID = division.id;
            EmployeeInsertService.Option title = askChoice(scanner,
                    "Choose job title (" + division.label + "):",
                    service.listJobTitlesForDivision(division.label));
            e.jobTitleID = title.id;

            section("Step 4 of 4: Contact details (optional, press Enter to skip)");
            e.mobilePhone            = askText(scanner, "Mobile phone (optional, Enter to skip): ", 20, false);
            e.emergencyContactName   = askText(scanner, "Emergency contact name (optional): ", 100, false);
            e.emergencyContactMobile = askText(scanner, "Emergency contact phone (optional): ", 20, false);

            System.out.println("\n" + BAR);
            System.out.println(" REVIEW NEW EMPLOYEE");
            System.out.println(BAR);
            row("Name", e.firstName + " " + e.lastName);
            row("Email", e.email);
            row("Hire date", String.valueOf(e.hireDate));
            row("Date of birth", String.valueOf(e.dob));
            row("Salary", "$" + String.format("%,.2f", e.salary));
            row("SSN", e.ssn);
            row("Address", e.street + ", " + e.city + ", " + e.state + " " + e.zip);
            row("Division", division.label);
            row("Job title", title.label);
            row("Phone", nz(e.mobilePhone));
            row("Emergency", nz(e.emergencyContactName) + " (" + nz(e.emergencyContactMobile) + ")");
            System.out.println(BAR);
            System.out.print("Save this employee? (Y/N): ");
            String confirm = scanner.nextLine().trim();
            if (!confirm.equalsIgnoreCase("Y")) {
                System.out.println("Cancelled. Nothing was saved.");
                return;
            }

            int newId = service.insertEmployee(e, role);
            System.out.println("Employee added successfully. New employee ID: " + newId);

        } catch (CancelException ex) {
            System.out.println("Cancelled. Nothing was saved.");
        } catch (SQLException ex) {
            System.out.println("Could not add employee. Database changes were rolled back.");
            System.err.println("Database error: " + ex.getMessage());
        }
    }

    // ---------- input helpers (re-ask until valid) ----------

    private static final String BAR = "==================================================";

    private static void section(String title) {
        System.out.println("\n--- " + title + " ---");
    }

    private static void row(String label, String value) {
        System.out.println(String.format("  %-14s %s", label + ":", value));
    }

    private static String read(Scanner scanner, String prompt) {
        System.out.print(prompt);
        String s = scanner.nextLine().trim();
        if (s.equalsIgnoreCase("cancel")) throw new CancelException();
        return s;
    }

    private static String askText(Scanner scanner, String prompt, int maxLen, boolean required) {
        while (true) {
            String s = read(scanner, prompt);
            if (s.isEmpty()) {
                if (!required) return null;
                System.out.println("This field is required.");
            } else if (s.length() > maxLen) {
                System.out.println("Too long (max " + maxLen + " characters).");
            } else {
                return s;
            }
        }
    }

    private static String askEmail(Scanner scanner) {
        while (true) {
            String s = askText(scanner, "Email: ", 65, true);
            if (s.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return s;
            System.out.println("That doesn't look like a valid email.");
        }
    }

    private static Date askDate(Scanner scanner, String prompt) {
        while (true) {
            String s = read(scanner, prompt);
            try {
                return Date.valueOf(s);
            } catch (IllegalArgumentException ex) {
                System.out.println("Invalid date. Use the format yyyy-mm-dd.");
            }
        }
    }

    private static BigDecimal askSalary(Scanner scanner) {
        while (true) {
            String s = read(scanner, "Salary (e.g. 55000.00): ").replace(",", "").replace("$", "");
            try {
                BigDecimal v = new BigDecimal(s);
                if (v.signum() <= 0) {
                    System.out.println("Salary must be greater than 0.");
                } else if (v.scale() > 2) {
                    System.out.println("Use at most 2 decimal places.");
                } else {
                    return v;
                }
            } catch (NumberFormatException ex) {
                System.out.println("Invalid number.");
            }
        }
    }

    private static String askSsn(Scanner scanner, EmployeeInsertService service) {
        while (true) {
            String digits = read(scanner, "SSN (9 digits): ").replaceAll("[^0-9]", "");
            if (digits.length() != 9) {
                System.out.println("SSN must be 9 digits.");
                continue;
            }
            String formatted = digits.substring(0, 3) + "-" + digits.substring(3, 5) + "-" + digits.substring(5);
            try {
                if (service.ssnExists(formatted)) {
                    System.out.println("An employee with that SSN already exists.");
                    continue;
                }
            } catch (SQLException ex) {
                System.out.println("Could not check SSN: " + ex.getMessage());
            }
            return formatted;
        }
    }

    private static EmployeeInsertService.Option askChoice(Scanner scanner, String label,
                                                          List<EmployeeInsertService.Option> options) {
        if (options.isEmpty()) {
            System.out.println("No options exist in the database for: " + label);
            throw new CancelException();
        }
        System.out.println("\n" + label);
        // Show 1, 2, 3... to the user; the real database ID stays inside the Option.
        for (int i = 0; i < options.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + options.get(i).label);
        }
        while (true) {
            String s = read(scanner, "Enter the number: ");
            try {
                int pick = Integer.parseInt(s);
                if (pick >= 1 && pick <= options.size()) {
                    return options.get(pick - 1);
                }
            } catch (NumberFormatException ex) {
                // fall through to message
            }
            System.out.println("Pick a number from 1 to " + options.size() + ".");
        }
    }

    private static String askState(Scanner scanner) {
        while (true) {
            String s = read(scanner, "State (2-letter code, e.g. GA): ").toUpperCase();
            if (s.matches("[A-Z]{2}")) return s;
            System.out.println("Enter exactly 2 letters.");
        }
    }

    private static String askZip(Scanner scanner) {
        while (true) {
            String s = read(scanner, "ZIP code: ");
            if (s.matches("\\d{5}(-\\d{4})?")) return s;
            System.out.println("Enter a ZIP like 30030 or 30030-1234.");
        }
    }

    private static String nz(String s) { return s == null ? "N/A" : s; }
}