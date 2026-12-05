import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

final class EmployeeUpdateConsole {
    private EmployeeUpdateConsole() { }

    static void run(Scanner scanner, Connection connection, UserRole role,
                    List<EmployeeSearchService.EmployeeRecord> results) {
        if (role != UserRole.HR_ADMIN) {
            System.out.println("Access denied. HR Administrator privileges are required.");
            return;
        }

        System.out.print("Enter an employee ID from these results to edit (Enter to return): ");
        String selectedId = scanner.nextLine().trim();
        if (selectedId.isEmpty()) return;

        EmployeeSearchService.EmployeeRecord selected = results.stream()
                .filter(employee -> Integer.toString(employee.empID).equals(selectedId))
                .findFirst().orElse(null);
        if (selected == null) {
            System.out.println("Select an employee ID from the search results.");
            return;
        }

        System.out.printf("Editing %s %s (ID %d).%n", selected.firstName, selected.lastName, selected.empID);
        Map<EmployeeUpdateService.Field, Object> changes = new EnumMap<>(EmployeeUpdateService.Field.class);
        try {
            while (true) {
                System.out.println("1) Name  2) Email  3) SSN  4) Hire date  5) Salary  6) Address");
                System.out.println("7) DOB  8) Mobile phone  9) Emergency contact");
                System.out.println("10) Replace job title assignments  11) Replace division assignments");
                System.out.print("Choose a field, 'save', or 'cancel': ");
                switch (scanner.nextLine().trim().toLowerCase(Locale.ROOT)) {
                    case "1":
                        changes.put(EmployeeUpdateService.Field.FIRST_NAME, name(scanner, "First name", 65));
                        changes.put(EmployeeUpdateService.Field.LAST_NAME, name(scanner, "Last name", 65));
                        break;
                    case "2":
                        changes.put(EmployeeUpdateService.Field.EMAIL, input(scanner, "Email",
                                "[^@\\s]+@[^@\\s]+\\.[^@\\s]+", 65));
                        break;
                    case "3":
                        String ssn = input(scanner, "SSN (9 digits or 123-45-6789)",
                                "(?:[0-9]{9}|[0-9]{3}-[0-9]{2}-[0-9]{4})", 11);
                        changes.put(EmployeeUpdateService.Field.SSN,
                                ssn.replace("-", "").replaceFirst("([0-9]{3})([0-9]{2})([0-9]{4})", "$1-$2-$3"));
                        break;
                    case "4":
                        changes.put(EmployeeUpdateService.Field.HIRE_DATE, date(scanner, "Hire date"));
                        break;
                    case "5":
                        changes.put(EmployeeUpdateService.Field.SALARY, new BigDecimal(
                                input(scanner, "Salary (positive whole number)", "0*[1-9][0-9]*", 20)));
                        break;
                    case "6":
                        changes.put(EmployeeUpdateService.Field.STREET, input(scanner, "Street", ".+", 150));
                        changes.put(EmployeeUpdateService.Field.CITY, input(scanner, "Existing city name", ".+", 100));
                        changes.put(EmployeeUpdateService.Field.STATE,
                                input(scanner, "Existing state (2-letter code)", "[A-Za-z]{2}", 2)
                                        .toUpperCase(Locale.ROOT));
                        changes.put(EmployeeUpdateService.Field.ZIP,
                                input(scanner, "ZIP code", "[0-9]{5}(-[0-9]{4})?", 10));
                        break;
                    case "7":
                        changes.put(EmployeeUpdateService.Field.DOB, date(scanner, "Date of birth"));
                        break;
                    case "8":
                        changes.put(EmployeeUpdateService.Field.MOBILE_PHONE, phone(scanner, "Mobile phone"));
                        break;
                    case "9":
                        changes.put(EmployeeUpdateService.Field.EMERGENCY_NAME, name(scanner, "Emergency contact name", 100));
                        changes.put(EmployeeUpdateService.Field.EMERGENCY_PHONE, phone(scanner, "Emergency contact phone"));
                        break;
                    case "10":
                        changes.put(EmployeeUpdateService.Field.TITLE, input(scanner, "Existing job title", ".+", 100));
                        break;
                    case "11":
                        changes.put(EmployeeUpdateService.Field.DIVISION, input(scanner, "Existing division", ".+", 100));
                        break;
                    case "save":
                        if (changes.isEmpty()) {
                            System.out.println("No changes to save.");
                            return;
                        }
                        new EmployeeUpdateService(connection).update(selected.empID, changes, role);
                        System.out.println("Update successful.");
                        return;
                    case "cancel":
                        System.out.println("Update canceled. Nothing was saved.");
                        return;
                    default:
                        System.out.println("Invalid option.");
                }
            }
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getMessage() + " No changes were saved.");
        } catch (SQLException ex) {
            System.out.println("Update failed. Check the database connection and search again.");
        }
    }

    private static Date date(Scanner scanner, String label) {
        String value = input(scanner, label + " (yyyy-mm-dd)", "[0-9]{4}-[0-9]{2}-[0-9]{2}", 10);
        LocalDate date;
        try {
            date = LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid " + label + ".");
        }
        if (date.getYear() < 1000) throw new IllegalArgumentException("Invalid " + label + ".");
        return Date.valueOf(date);
    }

    private static String name(Scanner scanner, String label, int maxLength) {
        return input(scanner, label, "[\\p{L}\\p{M}][\\p{L}\\p{M} .’'-]*", maxLength);
    }

    private static String phone(Scanner scanner, String label) {
        return input(scanner, label + " (10–15 digits)", "[0-9]{10,15}", 15);
    }

    private static String input(Scanner scanner, String label, String pattern, int maxLength) {
        System.out.print(label + ": ");
        String value = scanner.nextLine().trim();
        if (value.length() > maxLength || !value.matches(pattern)) {
            throw new IllegalArgumentException("Invalid value for " + label + ".");
        }
        return value;
    }
}
