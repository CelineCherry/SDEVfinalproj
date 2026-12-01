/**
 * One job-title or division subtotal row for reports 2 and 3.
 */

package reports;
import java.math.BigDecimal;

public class PayTotal {
    private String label;
    private BigDecimal gross;
    private BigDecimal net;

    public PayTotal() {
    }

    public String getLabel() { return this.label; }
    public void setLabel(String label) { this.label = label; }

    public BigDecimal getGross() { return this.gross; }
    public void setGross(BigDecimal gross) { this.gross = gross; }

    public BigDecimal getNet() { return this.net; }
    public void setNet(BigDecimal net) { this.net = net; }
}
