package cl.milsabores.api.repository;

import cl.milsabores.api.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByIdAsc();

    Optional<Product> findByCodeIgnoreCase(String code);

    long countByActiveTrue();

    boolean existsByCategoryId(Long categoryId);
}
