/**
 * Report 3: total pay for the reporting month grouped by division (HR admin only).
 */

package reports;
import java.util.Scanner;

public class PayByDivisionReport extends PayTotalReport {

    public PayByDivisionReport(int userId, String role, String url, String user,
                               String password, Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    @Override
    protected String labelColumn() { return "d.Name"; }

    @Override
    protected String joinClause() {
        return "JOIN employee_division ed ON ed.empid = p.empID " +
               "JOIN division d ON d.divID = ed.divID ";
    }

    @Override
    protected String reportTitle() { return "Total Pay for Month by Division"; }
}
