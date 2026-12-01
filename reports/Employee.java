/**
 * Employee row used by the new-hires and employees-by-title reports.
 */

package reports;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Employee {
    private int empId;
    private String name;
    private String email;
    private LocalDate hireDate;
    private String title;
    private String division;
    private BigDecimal salary;

    public Employee() {
        
    }

    public int getEmpId() { return this.empId; }
    public void setEmpId(int empId) { this.empId = empId; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return this.email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDate getHireDate() { return this.hireDate; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }

    public String getTitle() { return this.title; }
    public void setTitle(String title) { this.title = title; }

    public String getDivision() { return this.division; }
    public void setDivision(String division) { this.division = division; }

    public BigDecimal getSalary() { return this.salary; }
    public void setSalary(BigDecimal salary) { this.salary = salary; }
}
