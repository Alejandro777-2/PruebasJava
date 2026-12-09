package ec.udla.pruebas.commission;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class CommissionServiceInicialTest {

    private CommissionService service;

    @BeforeEach
    void setUp() {
        service = new CommissionService(mock(CommissionAuditLog.class));
    }

    @Test
    void deberiaAplicar1PorCientoEnTramoBajo() {
        assertThat(service.calculate("V-1", new BigDecimal("500.00"))).isEqualByComparingTo("5.00");
    }

    @Test
    void deberiaAplicar2PorCientoEnTramoMedio() {
        assertThat(service.calculate("V-1", new BigDecimal("3000.00"))).isEqualByComparingTo("60.00");
    }

    @Test
    void deberiaAplicar3PorCientoEnTramoAlto() {
        assertThat(service.calculate("V-1", new BigDecimal("10000.00"))).isEqualByComparingTo("300.00");
    }

    @Test
    void deberiaRechazarMontoNegativo() {
        assertThrows(IllegalArgumentException.class, () -> service.calculate("V-1", new BigDecimal("-1.00")));
    }
}
