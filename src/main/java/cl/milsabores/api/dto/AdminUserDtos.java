package cl.milsabores.api.dto;

import cl.milsabores.api.model.Role;
import jakarta.validation.constraints.*;
import java.time.LocalDate;

public final class AdminUserDtos {

    private AdminUserDtos() {}

    public record UserRequest(
        @NotBlank @Size(min = 7, max = 9) String run,
        @NotBlank @Size(max = 50) String name,
        @NotBlank @Size(max = 100) String lastname,

        @NotBlank @Email @Size(max = 100)
        @Pattern(
            regexp = "(?i)^[^@\\s]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
            message = "Dominio de correo no permitido."
        )
        String email,

        @NotBlank @Size(max = 30)
        @Pattern(regexp = "^(\\+?56)?\\s?9\\d{8}$")
        String phone,

        @Past LocalDate birthdate,

        @NotBlank @Size(max = 100) String region,
        @NotBlank @Size(max = 100) String comuna,
        @NotBlank @Size(max = 300) String address,

        String password,

        @NotNull Role role,
        @NotNull Boolean enabled
    ) {}

    public record UserDetail(
        Long id,
        String run,
        String name,
        String lastname,
        String email,
        String phone,
        LocalDate birthdate,
        String region,
        String comuna,
        String address,
        Role role,
        boolean enabled
    ) {}
}