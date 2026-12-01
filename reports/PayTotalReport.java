/**
 * Shared parent for the monthly total-pay reports; children supply the group-by column and join.
 */

package reports;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;

public abstract class PayTotalReport extends Report {

    protected PayTotalReport(int userId, String role, String url, String user,
                             String password, java.util.Scanner keyboard) {
        super(userId, role, url, user, password, keyboard);
    }

    protected abstract String labelColumn();
    protected abstract String joinClause();
    protected abstract String reportTitle();

    @Override
    public void run() {
        if (!requireHr()) return;

        ArrayList<PayTotal> totals = new ArrayList<>();
        LocalDate month = null;

        String sqlcommand =
            "SELECT " + labelColumn() + " AS label, " +
            "       SUM(p.earnings) AS gross, " +
            "       SUM(p.earnings - (p.fed_tax + p.fed_med + p.fed_SS + p.state_tax " +
            "                         + p.retire_401k + p.health_care)) AS net " +
            "FROM payroll p " + joinClause() +
            "WHERE p.pay_date >= ? AND p.pay_date < ? " +
            "GROUP BY " + labelColumn() + " " +
            "ORDER BY gross DESC";

        try (Connection myConn = connect()) {
            month = pickMonth(myConn);
            if (month == null) return;
            try (PreparedStatement myStmt = myConn.prepareStatement(sqlcommand)) {
                myStmt.setDate(1, Date.valueOf(month));
                myStmt.setDate(2, Date.valueOf(month.plusMonths(1)));
                try (ResultSet myRS = myStmt.executeQuery()) {
                    while (myRS.next()) {
                        PayTotal temp = new PayTotal();
                        temp.setLabel(myRS.getString("label"));
                        temp.setGross(myRS.getBigDecimal("gross"));
                        temp.setNet(myRS.getBigDecimal("net"));
                        totals.add(temp);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("ERROR " + e.getLocalizedMessage());
        }
        print(totals, month);
    }

    private LocalDate pickMonth(Connection myConn) throws SQLException {
        ArrayList<LocalDate> months = new ArrayList<>();
        String sql = "SELECT DISTINCT YEAR(pay_date) AS y, MONTH(pay_date) AS m " +
                     "FROM payroll ORDER BY y DESC, m DESC";
        try (Statement myStmt = myConn.createStatement();
             ResultSet myRS = myStmt.executeQuery(sql)) {
            while (myRS.next()) {
                months.add(LocalDate.of(myRS.getInt("y"), myRS.getInt("m"), 1));
            }
        }
        if (months.isEmpty()) {
            System.out.println("\n****ERROR**** No payroll data available\n");
            return null;
        }
        System.out.println("\nSelect a month to report:");
        for (int i = 0; i < months.size(); i++) {
            LocalDate m = months.get(i);
            System.out.printf("  %d) %s %d%n", i + 1, m.getMonth(), m.getYear());
        }
        while (true) {
            System.out.print("Choose a month: ");
            try {
                int choice = Integer.parseInt(keyboard.nextLine().trim());
                if (choice >= 1 && choice <= months.size()) {
                    return months.get(choice - 1);
                }
            } catch (NumberFormatException e) {
            }
            System.out.println("Invalid choice - enter a number from 1 to " + months.size());
        }
    }

    private void print(ArrayList<PayTotal> totals, LocalDate month) {
        System.out.println("\n\n\n" + reportTitle() + "\n");
        System.out.println("Month: " + month.getMonth() + " " + month.getYear());
        System.out.printf("%-25s %14s %14s%n",
            "TITLE / DIVISION", "GROSS PAY", "NET PAY");
        for (PayTotal t : totals) {
            System.out.printf("%-25s %14.2f %14.2f%n",
                t.getLabel(), t.getGross(), t.getNet());
        }
        System.out.println("\n" + totals.size() + " group(s).");
    }
}
