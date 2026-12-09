package ec.udla.pruebas.commission;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calcula la comision de una venta segun tramos (tiers):
 * <ul>
 *   <li>0.00 a 1000.00 → 1 %</li>
 *   <li>1000.01 a 5000.00 → 2 %</li>
 *   <li>mas de 5000.00 → 3 %</li>
 * </ul>
 * La tasa se aplica sobre el monto completo y el resultado se redondea a 2 decimales con HALF_UP.
 */
public class CommissionService {

    static final BigDecimal LIMITE_TRAMO_1 = new BigDecimal("1000.00");
    static final BigDecimal LIMITE_TRAMO_2 = new BigDecimal("5000.00");
    static final BigDecimal TASA_TRAMO_1 = new BigDecimal("0.01");
    static final BigDecimal TASA_TRAMO_2 = new BigDecimal("0.02");
    static final BigDecimal TASA_TRAMO_3 = new BigDecimal("0.03");

    private final CommissionAuditLog auditLog;

    public CommissionService(CommissionAuditLog auditLog) {
        this.auditLog = auditLog;
    }

    public BigDecimal calculate(String sellerId, BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("El monto es obligatorio");
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("El monto no puede ser negativo: " + amount);
        }
        BigDecimal rate = rateFor(amount);
        BigDecimal commission = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
        auditLog.record(sellerId, amount, rate, commission);
        return commission;
    }

    BigDecimal rateFor(BigDecimal amount) {
        if (amount.compareTo(LIMITE_TRAMO_1) <= 0) {
            return TASA_TRAMO_1;
        }
        if (amount.compareTo(LIMITE_TRAMO_2) <= 0) {
            return TASA_TRAMO_2;
        }
        return TASA_TRAMO_3;
    }
}
