import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Database side of "Add new employee". Inserts into employees, addresses and demographics
 * as ONE transaction: either everything saves or nothing does. empID is auto-generated.
 */
public final class EmployeeInsertService {
    private final Connection connection;

    public EmployeeInsertService(Connection connection) {
        if (connection == null) throw new IllegalArgumentException("Connection is required");
        this.connection = connection;
    }

    /** Everything needed to create one employee. */
    public static final class NewEmployee {
        public String firstName, lastName, email, ssn;   // ssn stored as ddd-dd-dddd
        public Date hireDate, dob;
        public BigDecimal salary;
        public String mobilePhone, emergencyContactName, emergencyContactMobile; // optional
        public String street, city, state, zip;           // state = 2-letter abbreviation
        public int jobTitleID, divID;                      // must be existing job_titles / division rows
    }

    /** One pickable choice (an existing job title or division). */
    public static final class Option {
        public final int id;
        public final String label;
        public Option(int id, String label) { this.id = id; this.label = label; }
    }

    public List<Option> listJobTitles() throws SQLException {
        List<Option> out = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT job_titleID, job_title FROM job_titles ORDER BY job_titleID");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new Option(rs.getInt(1), rs.getString(2)));
        }
        return out;
    }

    /**
     * Job titles that fit a division. The DB has no division-to-title link, so we match by title name:
     * Systems -> "software", Marketing -> "market", C-Suite -> "chief". If nothing matches
     * (e.g. HR), all job titles are returned.
     */
    public List<Option> listJobTitlesForDivision(String divisionLabel) throws SQLException {
        String d = divisionLabel == null ? "" : divisionLabel.toLowerCase();
        String keyword = null;
        if (d.contains("system")) keyword = "software";
        else if (d.contains("market")) keyword = "market";
        else if (d.contains("suite") || d.contains("exec")) keyword = "chief";

        if (keyword != null) {
            List<Option> out = new ArrayList<>();
            try (PreparedStatement ps = connection.prepareStatement(
                    "SELECT job_titleID, job_title FROM job_titles "
                  + "WHERE LOWER(job_title) LIKE ? ORDER BY job_titleID")) {
                ps.setString(1, "%" + keyword + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) out.add(new Option(rs.getInt(1), rs.getString(2)));
                }
            }
            if (!out.isEmpty()) return out;
        }
        return listJobTitles();
    }

    public List<Option> listDivisions() throws SQLException {
        List<Option> out = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT divID, Name, city FROM division ORDER BY divID");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString(2);
                out.add(new Option(rs.getInt(1), name != null ? name : rs.getString(3)));
            }
        }
        return out;
    }

    public boolean ssnExists(String ssn) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT 1 FROM employees WHERE SSN = ?")) {
            ps.setString(1, ssn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Inserts the employee and returns the new auto-generated empID. */
    public int insertEmployee(NewEmployee emp, UserRole role) throws SQLException {
        checkAdmin(role);
        if (!connection.getAutoCommit()) {
            throw new SQLException("Insert requires a connection with autoCommit enabled");
        }

        connection.setAutoCommit(false);
        try {
            if (ssnExists(emp.ssn)) {
                throw new SQLException("An employee with that SSN already exists");
            }

            int empID = nextEmpId();
            insertIntoEmployees(empID, emp);

            int cityID = findOrCreateCity(emp.city);
            int stateID = findOrCreateState(emp.state);
            insertAddress(empID, cityID, stateID, emp);
            insertDemographics(empID, emp);
            insertAssignments(empID, emp);

            connection.commit();
            return empID;
        } catch (SQLException | RuntimeException ex) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                ex.addSuppressed(rollbackError);
            }
            throw ex;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    // employees.empID is NOT auto_increment in the DB, so we generate max+1 ourselves.
    private int nextEmpId() throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COALESCE(MAX(empID), 0) + 1 FROM employees FOR UPDATE");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void insertIntoEmployees(int empID, NewEmployee e) throws SQLException {
        String sql = "INSERT INTO employees (empID, Fname, Lname, email, HireDate, Salary, SSN) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, empID);
            ps.setString(2, e.firstName);
            ps.setString(3, e.lastName);
            ps.setString(4, e.email);
            ps.setDate(5, e.hireDate);
            ps.setBigDecimal(6, e.salary);
            ps.setString(7, e.ssn);
            ps.executeUpdate();
        }
    }

    private int findOrCreateCity(String cityName) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT cityID FROM cities WHERE cityName = ?")) {
            ps.setString(1, cityName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO cities (cityName) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cityName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private int findOrCreateState(String abbreviation) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT stateID FROM states WHERE abbreviation = ?")) {
            ps.setString(1, abbreviation);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO states (abbreviation) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, abbreviation);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private void insertAddress(int empID, int cityID, int stateID, NewEmployee e) throws SQLException {
        String sql = "INSERT INTO addresses (empID, street, cityID, stateID, zip) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, empID);
            ps.setString(2, e.street);
            ps.setInt(3, cityID);
            ps.setInt(4, stateID);
            ps.setString(5, e.zip);
            ps.executeUpdate();
        }
    }

    private void insertDemographics(int empID, NewEmployee e) throws SQLException {
        String sql = "INSERT INTO demographics "
                   + "(empID, DOB, mobilePhone, emergencyContactName, emergencyContactMobile) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, empID);
            ps.setDate(2, e.dob);
            ps.setString(3, e.mobilePhone);
            ps.setString(4, e.emergencyContactName);
            ps.setString(5, e.emergencyContactMobile);
            ps.executeUpdate();
        }
    }

    private void insertAssignments(int empID, NewEmployee e) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO employee_job_titles (empID, job_titleID) VALUES (?, ?)")) {
            ps.setInt(1, empID);
            ps.setInt(2, e.jobTitleID);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO employee_division (empid, divID) VALUES (?, ?)")) {
            ps.setInt(1, empID);
            ps.setInt(2, e.divID);
            ps.executeUpdate();
        }
    }

    private static void checkAdmin(UserRole role) {
        if (role != UserRole.HR_ADMIN) {
            throw new SecurityException("Only HR Administrators may add employees");
        }
    }
}