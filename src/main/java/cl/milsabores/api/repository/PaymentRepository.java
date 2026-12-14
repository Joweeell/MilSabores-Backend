package cl.milsabores.api.repository;

import cl.milsabores.api.model.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBuyOrder(String buyOrder);

    Optional<Payment> findByToken(String token);

    Optional<Payment> findByIdAndCustomerId(Long id, Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.token = :token")
    Optional<Payment> findByTokenForUpdate(@Param("token") String token);
}
