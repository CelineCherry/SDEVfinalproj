/**
 * Report 2: total pay for the reporting month grouped by job title (HR admin only).
 */

package reports;
import java.util.Scanner;

public class PayByTitleReport extends PayTotalReport {

    public PayByTitleReport(int userId, String role, String url, String user,
                            String password, Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    @Override
    protected String labelColumn() { return "jt.job_title"; }

    @Override
    protected String joinClause() {
        return "JOIN employee_job_titles ej ON ej.empID = p.empID " +
               "JOIN job_titles jt ON jt.job_titleID = ej.job_titleID ";
    }

    @Override
    protected String reportTitle() { return "Total Pay for Month by Job Title"; }
}
