import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Saves the selected employee's edited fields in one transaction. */
final class EmployeeUpdateService {
    enum Field {
        FIRST_NAME("employees", "Fname"), LAST_NAME("employees", "Lname"),
        EMAIL("employees", "email"), SSN("employees", "SSN"),
        HIRE_DATE("employees", "HireDate"), SALARY("employees", "Salary"),
        STREET("addresses", "street"), CITY("addresses", "cityID"),
        STATE("addresses", "stateID"), ZIP("addresses", "zip"),
        DOB("demographics", "DOB"), MOBILE_PHONE("demographics", "mobilePhone"),
        EMERGENCY_NAME("demographics", "emergencyContactName"),
        EMERGENCY_PHONE("demographics", "emergencyContactMobile"),
        TITLE("employee_job_titles", "job_titleID"), DIVISION("employee_division", "divID");

        final String table;
        final String column;

        Field(String table, String column) {
            this.table = table;
            this.column = column;
        }
    }

    private final Connection connection;

    EmployeeUpdateService(Connection connection) {
        this.connection = connection;
    }

    void update(int empID, Map<Field, Object> edits, UserRole role) throws SQLException {
        if (role != UserRole.HR_ADMIN) {
            throw new SecurityException("Only HR Administrators may edit employees.");
        }
        if (edits.isEmpty()) return;
        if (!connection.getAutoCommit()) {
            throw new SQLException("Employee updates require auto-commit at entry.");
        }

        Map<Field, Object> values = new EnumMap<>(edits);
        connection.setAutoCommit(false);
        try {
            if (!exists("SELECT empID FROM employees WHERE empID = ? FOR UPDATE", empID)) {
                throw new IllegalArgumentException("The selected employee no longer exists.");
            }
            if (values.containsKey(Field.SSN) && exists(
                    "SELECT empID FROM employees WHERE REPLACE(SSN, '-', '') = ? AND empID <> ?",
                    values.get(Field.SSN).toString().replace("-", ""), empID)) {
                throw new IllegalArgumentException("Another employee already has that SSN.");
            }

            resolve(values, Field.CITY, "SELECT cityID FROM cities WHERE cityName = ?", "city");
            resolve(values, Field.STATE, "SELECT stateID FROM states WHERE abbreviation = ?", "state");
            resolve(values, Field.TITLE, "SELECT job_titleID FROM job_titles WHERE job_title = ?", "job title");
            resolve(values, Field.DIVISION, "SELECT divID FROM division WHERE Name = ?", "division");

            saveFields("employees", empID, values);
            saveFields("addresses", empID, values);
            saveFields("demographics", empID, values);
            replaceAssignment(Field.TITLE, empID, values);
            replaceAssignment(Field.DIVISION, empID, values);
            connection.commit();
        } catch (SQLException | RuntimeException ex) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                ex.addSuppressed(rollbackError);
                // Closing a failed transaction avoids committing it by enabling auto-commit.
                try {
                    connection.close();
                } catch (SQLException closeError) {
                    ex.addSuppressed(closeError);
                }
                throw ex;
            }
            try {
                connection.setAutoCommit(true);
            } catch (SQLException resetError) {
                ex.addSuppressed(resetError);
            }
            throw ex;
        }
        connection.setAutoCommit(true);
    }

    private void resolve(Map<Field, Object> values, Field field, String sql, String label) throws SQLException {
        if (!values.containsKey(field)) return;
        try (PreparedStatement statement = prepare(sql, values.get(field));
             ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) throw new IllegalArgumentException("Unknown " + label + ".");
            int id = rows.getInt(1);
            if (rows.next()) throw new IllegalArgumentException("Ambiguous " + label + ".");
            values.put(field, id);
        }
    }

    private void saveFields(String table, int empID, Map<Field, Object> values) throws SQLException {
        List<Field> fields = values.keySet().stream().filter(field -> field.table.equals(table)).toList();
        if (fields.isEmpty()) return;

        Object[] parameters = new Object[fields.size() + 1];
        for (int index = 0; index < fields.size(); index++) {
            parameters[index] = values.get(fields.get(index));
        }
        parameters[fields.size()] = empID;
        if (table.equals("employees") || exists("SELECT empID FROM " + table + " WHERE empID = ? FOR UPDATE", empID)) {
            String assignments = fields.stream().map(field -> field.column + " = ?")
                    .collect(Collectors.joining(", "));
            execute("UPDATE " + table + " SET " + assignments + " WHERE empID = ?", parameters);
        } else {
            String columns = fields.stream().map(field -> field.column).collect(Collectors.joining(", "));
            String placeholders = fields.stream().map(field -> "?").collect(Collectors.joining(", "));
            execute("INSERT INTO " + table + " (" + columns + ", empID) VALUES (" + placeholders + ", ?)", parameters);
        }
    }

    private void replaceAssignment(Field field, int empID, Map<Field, Object> values) throws SQLException {
        if (!values.containsKey(field)) return;
        execute("DELETE FROM " + field.table + " WHERE empID = ?", empID);
        execute("INSERT INTO " + field.table + " (empID, " + field.column + ") VALUES (?, ?)",
                empID, values.get(field));
    }

    private boolean exists(String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = prepare(sql, parameters);
             ResultSet rows = statement.executeQuery()) {
            return rows.next();
        }
    }

    private void execute(String sql, Object... parameters) throws SQLException {
        try (PreparedStatement statement = prepare(sql, parameters)) {
            statement.executeUpdate();
        }
    }

    private PreparedStatement prepare(String sql, Object... parameters) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        try {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            return statement;
        } catch (SQLException ex) {
            try {
                statement.close();
            } catch (SQLException closeError) {
                ex.addSuppressed(closeError);
            }
            throw ex;
        }
    }
}
