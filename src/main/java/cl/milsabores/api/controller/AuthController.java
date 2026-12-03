package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.RegisterRequest;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }

    @PostMapping("/register")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @GetMapping("/me")
    public UserResponse currentUser(@AuthenticationPrincipal AppUser user) {
        return new UserResponse(user.getId(), user.getName(), user.getLastname(), user.getEmail(), user.getPhone(), user.getRole(), user.isEnabled());
    }
}
