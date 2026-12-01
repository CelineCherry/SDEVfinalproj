/**
 * Report 5: all employees grouped by job title (HR admin only).
 */

package reports;
import java.sql.*;
import java.util.ArrayList;
import java.util.Scanner;

public class EmployeesByTitleReport extends Report {

    public EmployeesByTitleReport(int userId, String role, String url, String user,
                                  String password, Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    @Override
    public void run() {
        if (!requireHr()) return;

        ArrayList<Employee> employees = new ArrayList<>();
        String sqlcommand =
            "SELECT e.empID, CONCAT(e.Fname, ' ', e.Lname) AS name, " +
            "       e.Salary, jt.job_title " +
            "FROM employees e " +
            "JOIN employee_job_titles ej ON ej.empID = e.empID " +
            "JOIN job_titles jt ON jt.job_titleID = ej.job_titleID " +
            "ORDER BY jt.job_title, e.Lname";

        try (Connection myConn = connect();
             Statement myStmt = myConn.createStatement();
             ResultSet myRS = myStmt.executeQuery(sqlcommand)) {
            while (myRS.next()) {
                Employee temp = new Employee();
                temp.setEmpId(myRS.getInt("empID"));
                temp.setName(myRS.getString("name"));
                temp.setSalary(myRS.getBigDecimal("Salary"));
                temp.setTitle(myRS.getString("job_title"));
                employees.add(temp);
            }
        } catch (Exception e) {
            System.out.println("ERROR " + e.getLocalizedMessage());
        }
        print(employees);
    }

    private void print(ArrayList<Employee> employees) {
        System.out.println("\n\n\nAll Employees Grouped by Job Title\n");
        String currentTitle = "";
        for (Employee e : employees) {
            String title = nz(e.getTitle());
            if (!title.equals(currentTitle)) {
                currentTitle = title;
                int count = 0;
                for (Employee x : employees) {
                    if (title.equals(nz(x.getTitle()))) count++;
                }
                System.out.println("\n" + title + " (" + count + " employee" +
                                   (count == 1 ? "" : "s") + ")");
                System.out.printf("%-6s %-25s %12s%n", "ID", "NAME", "SALARY");
            }
            System.out.printf("%-6d %-25s %12.2f%n",
                e.getEmpId(), e.getName(), e.getSalary());
        }
        System.out.println("\n" + employees.size() + " employee(s).");
    }
}
