package cl.milsabores.api.service;

import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.AppUser;
import cl.milsabores.api.model.RefreshToken;
import cl.milsabores.api.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final long expiration;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(
            RefreshTokenRepository repository,
            @Value("${app.jwt.refresh-token-expiration}") long expiration) {

        this.repository = repository;
        this.expiration = expiration;
    }

    public record TokenResult(String token, AppUser user) {}

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Transactional
    public TokenResult create(AppUser user) {

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        repository.save(new RefreshToken(
                hash(token),
                user,
                Instant.now().plusSeconds(expiration)
        ));

        return new TokenResult(token, user);
    }

    @Transactional
    public TokenResult rotate(String token) {

        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Refresh token requerido.");
        }

        RefreshToken stored = repository.findByToken(hash(token))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "Refresh token invalido."));

        if (!stored.getExpiresAt().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "La sesion ha expirado.");
        }

        AppUser user = stored.getUser();

        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "La cuenta esta deshabilitada.");
        }

        repository.delete(stored);

        return create(user);
    }

    @Transactional
    public void revoke(String token) {
        if (token != null && !token.isBlank()) {
            repository.findByToken(hash(token))
                    .ifPresent(repository::delete);
        }
    }

    public long getExpiration() {
        return expiration;
    }
}
