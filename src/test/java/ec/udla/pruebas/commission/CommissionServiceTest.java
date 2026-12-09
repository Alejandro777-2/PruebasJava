package ec.udla.pruebas.commission;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CommissionServiceTest {

    @Mock
    private CommissionAuditLog auditLog;

    @InjectMocks
    private CommissionService service;

    @ParameterizedTest(name = "monto {0} -> tasa {1}")
    @DisplayName("Bordes de cada tramo: uno antes, en el limite y uno despues")
    @CsvSource({
            "0.00,    0.01",
            "999.99,  0.01",
            "1000.00, 0.01",
            "1000.01, 0.02",
            "4999.99, 0.02",
            "5000.00, 0.02",
            "5000.01, 0.03"
    })
    void deberiaElegirLaTasaDelTramoCorrectoEnCadaBorde(String monto, String tasaEsperada) {
        BigDecimal amount = new BigDecimal(monto);

        BigDecimal rate = service.rateFor(amount);

        assertThat(rate).isEqualByComparingTo(tasaEsperada);
    }

    @ParameterizedTest(name = "monto {0} -> comision {1}")
    @DisplayName("Comision calculada en los bordes de cada tramo")
    @CsvSource({
            "999.99,  10.00",
            "1000.00, 10.00",
            "1000.01, 20.00",
            "4999.99, 100.00",
            "5000.00, 100.00",
            "5000.01, 150.00"
    })
    void deberiaCalcularLaComisionEnLosBordesDeCadaTramo(String monto, String comisionEsperada) {
        BigDecimal amount = new BigDecimal(monto);

        BigDecimal commission = service.calculate("V-1", amount);

        assertThat(commission).isEqualByComparingTo(comisionEsperada);
    }

    @ParameterizedTest(name = "monto {0} -> {1} (sin redondear: {2})")
    @DisplayName("Redondeo HALF_UP a 2 decimales")
    @CsvSource({
            "1000.25, 20.01, 20.005",
            "1000.24, 20.00, 20.0048",
            "0.50,    0.01,  0.005",
            "0.49,    0.00,  0.0049"
    })
    void deberiaRedondearHaciaArribaDesdeLaMitadADosDecimales(String monto, String esperado, String sinRedondear) {
        BigDecimal amount = new BigDecimal(monto);

        BigDecimal commission = service.calculate("V-1", amount);

        assertThat(commission).isEqualTo(new BigDecimal(esperado));
        assertThat(commission.scale()).isEqualTo(2);
    }

    @Test
    void deberiaDevolverComisionCeroCuandoElMontoEsCero() {
        BigDecimal amount = new BigDecimal("0.00");

        BigDecimal commission = service.calculate("V-1", amount);

        assertThat(commission).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void deberiaRechazarMontoNegativoSinRegistrarAuditoria() {
        BigDecimal amount = new BigDecimal("-0.01");

        assertThatThrownBy(() -> service.calculate("V-1", amount))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("negativo");
        verifyNoInteractions(auditLog);
    }

    @Test
    void deberiaRechazarMontoNuloConIllegalArgumentException() {
        assertThatThrownBy(() -> service.calculate("V-1", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("obligatorio");
        verifyNoInteractions(auditLog);
    }

    @Test
    void deberiaRegistrarEnAuditoriaElMontoLaTasaYLaComision() {
        BigDecimal amount = new BigDecimal("1000.25");

        service.calculate("V-7", amount);

        verify(auditLog).record("V-7", amount, new BigDecimal("0.02"), new BigDecimal("20.01"));
    }
}
