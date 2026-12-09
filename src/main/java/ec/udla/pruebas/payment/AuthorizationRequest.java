package ec.udla.pruebas.payment;

import java.math.BigDecimal;

public record AuthorizationRequest(String orderId, BigDecimal amount, String currency) {
}
