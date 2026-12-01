/**
 * One pay statement row for report 1.
 */

package reports;
import java.math.BigDecimal;
import java.time.LocalDate;

public class PayStub {
    private LocalDate payDate;
    private int payId;
    private BigDecimal gross;
    private BigDecimal fedTax;
    private BigDecimal fedMed;
    private BigDecimal fedSs;
    private BigDecimal stateTax;
    private BigDecimal retire401k;
    private BigDecimal healthCare;
    private BigDecimal net;

    public PayStub() {
        
    }

    public LocalDate getPayDate() { return this.payDate; }
    public void setPayDate(LocalDate payDate) { this.payDate = payDate; }

    public int getPayId() { return this.payId; }
    public void setPayId(int payId) { this.payId = payId; }

    public BigDecimal getGross() { return this.gross; }
    public void setGross(BigDecimal gross) { this.gross = gross; }

    public BigDecimal getFedTax() { return this.fedTax; }
    public void setFedTax(BigDecimal fedTax) { this.fedTax = fedTax; }

    public BigDecimal getFedMed() { return this.fedMed; }
    public void setFedMed(BigDecimal fedMed) { this.fedMed = fedMed; }

    public BigDecimal getFedSs() { return this.fedSs; }
    public void setFedSs(BigDecimal fedSs) { this.fedSs = fedSs; }

    public BigDecimal getStateTax() { return this.stateTax; }
    public void setStateTax(BigDecimal stateTax) { this.stateTax = stateTax; }

    public BigDecimal getRetire401k() { return this.retire401k; }
    public void setRetire401k(BigDecimal retire401k) { this.retire401k = retire401k; }

    public BigDecimal getHealthCare() { return this.healthCare; }
    public void setHealthCare(BigDecimal healthCare) { this.healthCare = healthCare; }

    public BigDecimal getNet() { return this.net; }
    public void setNet(BigDecimal net) { this.net = net; }
}
