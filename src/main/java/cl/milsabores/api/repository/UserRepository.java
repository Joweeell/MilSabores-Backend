package cl.milsabores.api.repository;

import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
    Optional<AppUser> findByRunIgnoreCase(String run);

    long countByRoleAndEnabledTrue(Role role);
}
