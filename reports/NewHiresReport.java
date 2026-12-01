/**
 * Report 4: employees hired between two user-entered dates.
 */

package reports;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Scanner;

public class NewHiresReport extends Report {

    public NewHiresReport(int userId, String role, String url, String user,
                          String password, Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    @Override
    public void run() {
        LocalDate from = readDate("Hire date from");
        LocalDate to   = readDate("Hire date to (exclusive)");

        ArrayList<Employee> hires = new ArrayList<>();
        String sqlcommand =
            "SELECT e.empID, CONCAT(e.Fname, ' ', e.Lname) AS name, e.email, " +
            "       e.HireDate, jt.job_title, d.Name AS division " +
            "FROM employees e " +
            "LEFT JOIN employee_job_titles ej ON ej.empID = e.empID " +
            "LEFT JOIN job_titles jt ON jt.job_titleID = ej.job_titleID " +
            "LEFT JOIN employee_division ed ON ed.empid = e.empID " +
            "LEFT JOIN division d ON d.divID = ed.divID " +
            "WHERE e.HireDate >= ? AND e.HireDate < ? " +
            "ORDER BY e.HireDate DESC, e.Lname";

        try (Connection myConn = connect();
             PreparedStatement myStmt = myConn.prepareStatement(sqlcommand)) {
            myStmt.setDate(1, Date.valueOf(from));
            myStmt.setDate(2, Date.valueOf(to));
            try (ResultSet myRS = myStmt.executeQuery()) {
                while (myRS.next()) {
                    Employee temp = new Employee();
                    temp.setEmpId(myRS.getInt("empID"));
                    temp.setName(myRS.getString("name"));
                    temp.setEmail(myRS.getString("email"));
                    temp.setHireDate(myRS.getDate("HireDate").toLocalDate());
                    temp.setTitle(myRS.getString("job_title"));
                    temp.setDivision(myRS.getString("division"));
                    hires.add(temp);
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR " + e.getLocalizedMessage());
        }
        print(hires);
    }

    private void print(ArrayList<Employee> hires) {
        System.out.println("\n\n\nNew Employee Hires\n");
        System.out.printf("%-5s %-22s %-28s %-12s %-20s %s%n",
            "ID", "NAME", "EMAIL", "HIRE DATE", "JOB TITLE", "DIVISION");
        for (Employee e : hires) {
            System.out.printf("%-5d %-22s %-28s %-12s %-20s %s%n",
                e.getEmpId(), e.getName(), e.getEmail(), e.getHireDate().toString(),
                nz(e.getTitle()), nz(e.getDivision()));
        }
        System.out.println("\n" + hires.size() + " new hire(s).");
    }
}
