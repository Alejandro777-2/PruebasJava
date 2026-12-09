package ec.udla.pruebas.transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByCreatedAtBetweenOrderByCreatedAtAsc(LocalDateTime desde, LocalDateTime hasta);

    @Query("select coalesce(sum(t.amount), 0) from Transaction t where t.createdAt >= :desde and t.createdAt < :hasta")
    BigDecimal sumAmountInHalfOpenRange(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
