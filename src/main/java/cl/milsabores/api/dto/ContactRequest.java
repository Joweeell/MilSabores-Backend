package cl.milsabores.api.dto;

import jakarta.validation.constraints.*;

public record ContactRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Email @Size(max = 100) String email,
    @NotBlank @Size(min = 10, max = 500) String message
) {}