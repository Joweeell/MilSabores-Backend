package cl.milsabores.api.repository;

import cl.milsabores.api.model.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findAllByOrderByCreatedAtDesc();

    List<CustomerOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    long countByCreatedAtGreaterThanEqual(Instant since);
}
