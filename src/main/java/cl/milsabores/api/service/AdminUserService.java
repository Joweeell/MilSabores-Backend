package cl.milsabores.api.service;

import cl.milsabores.api.dto.AdminUserDtos.UserRequest;
import cl.milsabores.api.dto.AdminUserDtos.UserDetail;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.Role;
import cl.milsabores.api.repository.UserRepository;
import cl.milsabores.api.util.RunValidator;
import cl.milsabores.api.util.LocationValidator;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AdminUserService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AdminUserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UserDetail> list() {
        return users.findAll().stream()
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserDetail get(Long id) {
        return response(find(id));
    }

    @Transactional
    public UserDetail create(UserRequest request) {
        validate(request, null, true);

        AppUser user = new AppUser(
            request.name().trim(),
            request.lastname().trim(),
            request.email().trim().toLowerCase(Locale.ROOT),
            request.phone().trim(),
            request.birthdate(),
            encoder.encode(request.password()),
            request.role()
        );

        applyProfile(user, request);
        user.setEnabled(request.enabled());

        return response(users.save(user));
    }

    @Transactional
    public UserDetail update(Long id, UserRequest request, String actorEmail) {
        AppUser user = find(id);

        validate(request, id, false);

        boolean removingAdmin =
                user.getRole() == Role.ADMIN
                && user.isEnabled()
                && (request.role() != Role.ADMIN || !request.enabled());

        if (removingAdmin && users.countByRoleAndEnabledTrue(Role.ADMIN) <= 1) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Debe existir al menos un administrador activo."
            );
        }

        if (user.getEmail().equalsIgnoreCase(actorEmail)
                && (request.role() != Role.ADMIN || !request.enabled())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "No puedes desactivar ni cambiar tu propio rol."
            );
        }

        applyProfile(user, request);
        user.setRole(request.role());
        user.setEnabled(request.enabled());

        if (request.password() != null && !request.password().isEmpty()) {
            user.setPassword(encoder.encode(request.password()));
        }

        return response(users.save(user));
    }

    private void applyProfile(AppUser user, UserRequest request) {
        user.updateProfile(
            request.run().toUpperCase(Locale.ROOT),
            request.name().trim(),
            request.lastname().trim(),
            request.email().trim().toLowerCase(Locale.ROOT),
            request.phone().trim(),
            request.birthdate(),
            request.region().trim(),
            request.comuna().trim(),
            request.address().trim()
        );
    }

    private void validate(UserRequest request, Long id, boolean creating) {
        if (!LocationValidator.isValid(request.region(), request.comuna())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "La comuna no pertenece a la region seleccionada."
            );
        }

        if (!RunValidator.isValid(request.run())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST, "RUN invalido."
            );
        }

        users.findByRunIgnoreCase(request.run()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(
                    HttpStatus.CONFLICT, "El RUN ya esta registrado."
                );
            }
        });

        users.findByEmailIgnoreCase(request.email().trim()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ApiException(
                    HttpStatus.CONFLICT, "El correo ya esta registrado."
                );
            }
        });

        String password = request.password();

        if (creating || (password != null && !password.isEmpty())) {
            if (password == null || password.isBlank()
                    || password.length() < 4 || password.length() > 10) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "La contrasena debe tener entre 4 y 10 caracteres."
                );
            }
        }
    }

    private AppUser find(Long id) {
        return users.findById(id).orElseThrow(() ->
            new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado.")
        );
    }

    private UserDetail response(AppUser user) {
        return new UserDetail(
            user.getId(),
            user.getRun(),
            user.getName(),
            user.getLastname(),
            user.getEmail(),
            user.getPhone(),
            user.getBirthdate(),
            user.getRegion(),
            user.getComuna(),
            user.getAddress(),
            user.getRole(),
            user.isEnabled()
        );
    }
}