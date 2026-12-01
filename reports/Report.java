/**
 * Base class for all reports: shared connection, role check, date prompt, and the run() contract.
 */

package reports;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.Scanner;

public abstract class Report {

    protected final int userId;
    protected final String role;
    protected final String url;
    protected final String user;
    protected final String password;
    protected final Scanner keyboard;

    protected Report(int userId, String role, String url, String user,
                     String password, Scanner keyboard) {
        this.userId = userId;
        this.role = role;
        this.url = url;
        this.user = user;
        this.password = password;
        this.keyboard = keyboard;
    }

protected Connection connect() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        return DriverManager.getConnection(url, user, password);
    }

protected boolean requireHr() {
        if (!"HR_ADMIN".equals(role)) {
            System.out.println("\n\n****ERROR**** HR Admin access required for this report\n\n");
            return false;
        }
        return true;
    }

    protected LocalDate readDate(String label) {
        while (true) {
            System.out.print(label + " (yyyy-MM-dd): ");
            try {
                return LocalDate.parse(keyboard.nextLine().trim());
            } catch (Exception e) {
                System.out.println("Invalid date - use format 2025-02-01.");
            }
        }
    }

    protected static String nz(String s) { return s == null ? "-" : s; }

public abstract void run();
}
