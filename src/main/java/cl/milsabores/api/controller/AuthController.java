package cl.milsabores.api.controller;

import cl.milsabores.api.dto.ApiDtos.RegisterRequest;
import cl.milsabores.api.dto.ApiDtos.UserResponse;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.service.AuthService;
import cl.milsabores.api.service.JwtService;
import cl.milsabores.api.service.RefreshTokenService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthenticationManager authenticationManager;
    private final boolean secureCookie;

    public AuthController(
            AuthService authService,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            AuthenticationManager authenticationManager,
            @Value("${app.jwt.secure-cookie:false}") boolean secureCookie) {

        this.authService = authService;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.authenticationManager = authenticationManager;
        this.secureCookie = secureCookie;
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(max = 72) String password) {}

    public record TokenResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            UserResponse user) {}

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }

    @PostMapping("/register")
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            @CookieValue(name = "refresh_token", required = false) String oldToken) {

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.email().trim(), request.password()));

        } catch (AuthenticationException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Correo o contrasena incorrectos.");
        }

        AppUser user = (AppUser) authentication.getPrincipal();

        refreshTokenService.revoke(oldToken);

        return tokenResponse(refreshTokenService.create(user));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = "refresh_token", required = false) String refreshToken) {

        return tokenResponse(refreshTokenService.rotate(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refresh_token", required = false) String refreshToken) {

        refreshTokenService.revoke(refreshToken);

        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    @GetMapping("/me")
    public ProfileResponse currentUser(@AuthenticationPrincipal AppUser user) {
        return new ProfileResponse(
            user.getId(),
            user.getName(),
            user.getLastname(),
            user.getEmail(),
            user.getPhone(),
            user.getRole(),
            user.isEnabled(),
            user.getRun(),
            user.getBirthdate(),
            user.getRegion(),
            user.getComuna(),
            user.getAddress()
        );
    }

    public record ProfileResponse(
        Long id,
        String name,
        String lastname,
        String email,
        String phone,
        cl.milsabores.api.model.Role role,
        boolean enabled,
        String run,
        java.time.LocalDate birthdate,
        String region,
        String comuna,
        String address
    ) {}

    private ResponseEntity<TokenResponse> tokenResponse(
            RefreshTokenService.TokenResult result) {

        AppUser user = result.user();

        String accessToken = jwtService.generateAccessToken(user);

        ResponseCookie cookie = ResponseCookie
                .from("refresh_token", result.token())
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(Duration.ofSeconds(refreshTokenService.getExpiration()))
                .build();

        TokenResponse response = new TokenResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenExpiration(),
                toUserResponse(user));

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(response);
    }

    private UserResponse toUserResponse(AppUser user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getLastname(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled());
    }
}
