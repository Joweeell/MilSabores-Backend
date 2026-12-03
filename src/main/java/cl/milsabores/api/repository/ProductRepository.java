package cl.milsabores.api.repository;

import cl.milsabores.api.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByIdAsc();

    long countByActiveTrue();

    boolean existsByCategoryId(Long categoryId);
}
