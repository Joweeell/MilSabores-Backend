package cl.milsabores.api.service;

import cl.milsabores.api.dto.ApiDtos.RegisterRequest;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.Role;
import cl.milsabores.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }
        AppUser user = new AppUser(
                request.name().trim(), request.lastname().trim(), email,
                request.phone().trim(), request.birthdate(), passwordEncoder.encode(request.password()), Role.CUSTOMER);
        AppUser saved = users.save(user);
        return new UserResponse(saved.getId(), saved.getName(), saved.getLastname(), saved.getEmail(), saved.getPhone(), saved.getRole(), saved.isEnabled());
    }
}
