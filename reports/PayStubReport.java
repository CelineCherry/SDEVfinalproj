/**
 * Report 1: the logged-in employee's pay statement history, newest pay date first.
 */

package reports;
import java.sql.*;
import java.util.ArrayList;
import java.util.Scanner;

public class PayStubReport extends Report {

    public PayStubReport(int userId, String role, String url, String user,
                         String password, Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    @Override
    public void run() {
        ArrayList<PayStub> stubs = new ArrayList<>();
        String sqlcommand =
            "SELECT p.pay_date, p.payID, p.earnings AS gross_pay, " +
            "       p.fed_tax, p.fed_med, p.fed_SS, p.state_tax, " +
            "       p.retire_401k, p.health_care, " +
            "       p.earnings - (p.fed_tax + p.fed_med + p.fed_SS + p.state_tax " +
            "                     + p.retire_401k + p.health_care) AS net_pay " +
            "FROM payroll p " +
            "WHERE p.empID = ? " +
            "ORDER BY p.pay_date DESC";

        try (Connection myConn = connect();
             PreparedStatement myStmt = myConn.prepareStatement(sqlcommand)) {
            myStmt.setInt(1, userId);
            try (ResultSet myRS = myStmt.executeQuery()) {
                while (myRS.next()) {
                    PayStub temp = new PayStub();
                    temp.setPayDate(myRS.getDate("pay_date").toLocalDate());
                    temp.setPayId(myRS.getInt("payID"));
                    temp.setGross(myRS.getBigDecimal("gross_pay"));
                    temp.setFedTax(myRS.getBigDecimal("fed_tax"));
                    temp.setFedMed(myRS.getBigDecimal("fed_med"));
                    temp.setFedSs(myRS.getBigDecimal("fed_SS"));
                    temp.setStateTax(myRS.getBigDecimal("state_tax"));
                    temp.setRetire401k(myRS.getBigDecimal("retire_401k"));
                    temp.setHealthCare(myRS.getBigDecimal("health_care"));
                    temp.setNet(myRS.getBigDecimal("net_pay"));
                    stubs.add(temp);
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR " + e.getLocalizedMessage());
        }
        print(stubs);
    }

    private void print(ArrayList<PayStub> stubs) {
        System.out.println("\n\n\nPay Statement History\n");
        System.out.printf("%-12s %10s %10s %10s %10s %10s %10s %10s %10s%n",
            "PAY DATE", "GROSS", "FED TAX", "MED", "SS", "STATE", "401K", "HEALTH", "NET");
        for (PayStub p : stubs) {
            System.out.printf("%-12s %10.2f %10.2f %10.2f %10.2f %10.2f %10.2f %10.2f %10.2f%n",
                p.getPayDate().toString(), p.getGross(), p.getFedTax(), p.getFedMed(),
                p.getFedSs(), p.getStateTax(), p.getRetire401k(), p.getHealthCare(), p.getNet());
        }
        System.out.println("\n" + stubs.size() + " pay statement(s).");
    }
}
