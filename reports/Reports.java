/**
 * Dispatcher that selects and runs the requested report class.
 */

package reports;

import java.util.Scanner;

public class Reports {

public static void Reports(String reportName, int userId, String role, String url,
                               String user, String password, Scanner keyboard) {
        Report report;

        if (reportName.equalsIgnoreCase("paystub")) {
            report = new PayStubReport(userId, role, url, user, password, keyboard);
        } else if (reportName.equalsIgnoreCase("paybytitle")) {
            report = new PayByTitleReport(userId, role, url, user, password, keyboard);
        } else if (reportName.equalsIgnoreCase("paybydivision")) {
            report = new PayByDivisionReport(userId, role, url, user, password, keyboard);
        } else if (reportName.equalsIgnoreCase("newhires")) {
            report = new NewHiresReport(userId, role, url, user, password, keyboard);
        } else if (reportName.equalsIgnoreCase("employeesbytitle")) {
            report = new EmployeesByTitleReport(userId, role, url, user, password, keyboard);
        } else {
            System.out.println("\n\n****ERROR**** Invalid report requested\n\n");
            return;
        }

        report.run();
    }
}
