import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database side of search. Looks up employees by empID, name, DOB, or SSN. */
public final class EmployeeSearchService {
    private final Connection connection;

    public EmployeeSearchService(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("Connection is required");
        this.connection = connection;
    }

    /** One search result row (employee + demographics + address). */
    public static final class EmployeeRecord {
        public int empID;
        public String firstName, lastName, email, ssn;
        public Date hireDate, dob;
        public double salary;
        public String mobilePhone, emergencyContactName, emergencyContactMobile;
        public String street, city, state, zip;
        public String jobTitles, divisions;
    }

    private static final String BASE_SQL =
            "SELECT e.empID, e.Fname, e.Lname, e.email, e.HireDate, e.Salary, e.SSN, "
          + "d.DOB, d.mobilePhone, d.emergencyContactName, d.emergencyContactMobile, "
          + "a.street, c.cityName, s.abbreviation AS stateAbbr, a.zip, "
          + "(SELECT GROUP_CONCAT(jt.job_title ORDER BY jt.job_title SEPARATOR ', ') "
          + " FROM employee_job_titles ej JOIN job_titles jt ON jt.job_titleID = ej.job_titleID "
          + " WHERE ej.empID = e.empID) AS jobTitles, "
          + "(SELECT GROUP_CONCAT(dv.Name ORDER BY dv.Name SEPARATOR ', ') "
          + " FROM employee_division ed JOIN division dv ON dv.divID = ed.divID "
          + " WHERE ed.empid = e.empID) AS divisions "
          + "FROM employees e "
          + "LEFT JOIN demographics d ON d.empID = e.empID "
          + "LEFT JOIN addresses a ON a.empID = e.empID "
          + "LEFT JOIN cities c ON c.cityID = a.cityID "
          + "LEFT JOIN states s ON s.stateID = a.stateID ";

    private static final String ORDER_SQL = " ORDER BY e.Lname, e.Fname";

    public List<EmployeeRecord> searchByEmpId(int empID) throws SQLException {
        return run("WHERE e.empID = ?", ps -> ps.setInt(1, empID));
    }

    /** "Smith" matches first or last name; "John Smith" matches first AND last. Partial matches OK. */
    public List<EmployeeRecord> searchByName(String name) throws SQLException {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return run("WHERE e.Fname LIKE ? AND e.Lname LIKE ?", ps -> {
                ps.setString(1, "%" + parts[0] + "%");
                ps.setString(2, "%" + parts[parts.length - 1] + "%");
            });
        }
        return run("WHERE e.Fname LIKE ? OR e.Lname LIKE ?", ps -> {
            ps.setString(1, "%" + parts[0] + "%");
            ps.setString(2, "%" + parts[0] + "%");
        });
    }

    public List<EmployeeRecord> searchByDob(Date dob) throws SQLException {
        return run("WHERE d.DOB = ?", ps -> ps.setDate(1, dob));
    }

    /** Accepts 123-45-6789 or 123456789. */
    public List<EmployeeRecord> searchBySsn(String ssn) throws SQLException {
        String digits = ssn.replaceAll("[^0-9]", "");
        return run("WHERE REPLACE(e.SSN, '-', '') = ?", ps -> ps.setString(1, digits));
    }

    @FunctionalInterface
    private interface Binder { void bind(PreparedStatement ps) throws SQLException; }

    private List<EmployeeRecord> run(String where, Binder binder) throws SQLException {
        List<EmployeeRecord> results = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(BASE_SQL + where + ORDER_SQL)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EmployeeRecord r = new EmployeeRecord();
                    r.empID = rs.getInt("empID");
                    r.firstName = rs.getString("Fname");
                    r.lastName = rs.getString("Lname");
                    r.email = rs.getString("email");
                    r.hireDate = rs.getDate("HireDate");
                    r.salary = rs.getDouble("Salary");
                    r.ssn = rs.getString("SSN");
                    r.dob = rs.getDate("DOB");
                    r.mobilePhone = rs.getString("mobilePhone");
                    r.emergencyContactName = rs.getString("emergencyContactName");
                    r.emergencyContactMobile = rs.getString("emergencyContactMobile");
                    r.street = rs.getString("street");
                    r.city = rs.getString("cityName");
                    r.state = rs.getString("stateAbbr");
                    r.zip = rs.getString("zip");
                    r.jobTitles = rs.getString("jobTitles");
                    r.divisions = rs.getString("divisions");
                    results.add(r);
                }
            }
        }
        return results;
    }
}