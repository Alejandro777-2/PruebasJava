package ec.udla.pruebas.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pruebas compartidas: se ejecutan identicas sobre H2 y sobre Postgres (Testcontainers).
 * Rango consultado: 2026-12-01 00:00:00 a 2026-12-31 23:59:59 (Between incluye ambos bordes).
 */
abstract class AbstractTransactionRepositoryTest {

    static final LocalDateTime DESDE = LocalDateTime.of(2026, 12, 1, 0, 0, 0);
    static final LocalDateTime HASTA = LocalDateTime.of(2026, 12, 31, 23, 59, 59);

    @Autowired
    private TransactionRepository repository;

    @BeforeEach
    void cargarDatos() {
        repository.deleteAll();
        repository.saveAllAndFlush(List.of(
                nueva("un-segundo-antes", "10.00", DESDE.minusSeconds(1)),
                nueva("borde-inicio", "20.00", DESDE),
                nueva("dentro", "30.00", LocalDateTime.of(2026, 12, 15, 12, 0)),
                nueva("borde-fin", "40.00", HASTA),
                nueva("un-segundo-despues", "50.00", HASTA.plusSeconds(1))));
    }

    @Test
    void deberiaIncluirLasTransaccionesDentroDelRangoYEnAmbosBordesOrdenadas() {
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(DESDE, HASTA);

        assertThat(resultado)
                .extracting(Transaction::getDescription)
                .containsExactly("borde-inicio", "dentro", "borde-fin");
    }

    @Test
    void deberiaExcluirLasTransaccionesUnSegundoAntesYUnSegundoDespuesDelRango() {
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(DESDE, HASTA);

        assertThat(resultado)
                .extracting(Transaction::getDescription)
                .doesNotContain("un-segundo-antes", "un-segundo-despues");
    }

    @Test
    void deberiaDevolverListaVaciaCuandoNingunaTransaccionCaeEnElRango() {
        List<Transaction> resultado = repository.findByCreatedAtBetweenOrderByCreatedAtAsc(
                LocalDateTime.of(2025, 1, 1, 0, 0), LocalDateTime.of(2025, 1, 31, 23, 59, 59));

        assertThat(resultado).isEmpty();
    }

    @Test
    void deberiaSumarSoloElRangoSemiabiertoQueExcluyeElLimiteSuperior() {
        BigDecimal total = repository.sumAmountInHalfOpenRange(DESDE, HASTA.plusSeconds(1));

        assertThat(total).isEqualByComparingTo("90.00");
    }

    private static Transaction nueva(String descripcion, String monto, LocalDateTime fecha) {
        return new Transaction(descripcion, new BigDecimal(monto), fecha);
    }
}