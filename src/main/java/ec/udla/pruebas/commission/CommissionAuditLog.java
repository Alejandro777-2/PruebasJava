package ec.udla.pruebas.commission;

import java.math.BigDecimal;

public interface CommissionAuditLog {

    void record(String sellerId, BigDecimal amount, BigDecimal rate, BigDecimal commission);
}
