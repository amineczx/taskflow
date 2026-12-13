package com.amine.taskflow.auth;

import com.amine.taskflow.common.config.AppProperties;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.security.SecureTokens;
import com.amine.taskflow.user.PasswordChangedEvent;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RefreshTokenService {

    public record Rotation(Long userId, String refreshToken) {
    }

    private final RefreshTokenRepository tokens;
    private final AppProperties properties;
    private final Clock clock;

    public String issue(Long userId) {
        String token = SecureTokens.generate();
        Instant expiresAt = clock.instant().plus(properties.jwt().refreshTokenTtl());
        tokens.save(new RefreshToken(userId, SecureTokens.hash(token), expiresAt));
        return token;
    }

    /**
     * Replaces a refresh token by a new one. Presenting an already rotated token means two parties
     * hold it, so every session of the user is closed; that revocation must survive the exception.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Rotation rotate(String presented) {
        Instant now = clock.instant();
        RefreshToken token = tokens.findByTokenHash(SecureTokens.hash(presented))
                .orElseThrow(RefreshTokenService::invalid);
        if (token.getRevokedReason() == RevocationReason.ROTATED) {
            log.warn("Refresh token reuse detected for user {}: revoking every session", token.getUserId());
            tokens.revokeAll(token.getUserId(), RevocationReason.REUSE_DETECTED, now);
            throw invalid();
        }
        if (token.getRevokedAt() != null || !token.getExpiresAt().isAfter(now)) {
            throw invalid();
        }
        token.revoke(RevocationReason.ROTATED, now);
        return new Rotation(token.getUserId(), issue(token.getUserId()));
    }

    /** Idempotent: an unknown or already revoked token is not an error. */
    public void revoke(String presented) {
        tokens.findByTokenHash(SecureTokens.hash(presented))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.revoke(RevocationReason.LOGOUT, clock.instant()));
    }

    @EventListener
    void onPasswordChanged(PasswordChangedEvent event) {
        tokens.revokeAll(event.userId(), RevocationReason.PASSWORD_CHANGED, clock.instant());
    }

    @Scheduled(cron = "0 0 3 * * *")
    void deleteExpiredTokens() {
        int deleted = tokens.deleteExpired(clock.instant());
        log.debug("{} expired refresh tokens deleted", deleted);
    }

    private static ApiException invalid() {
        return ApiException.unauthorized("Session expirée, veuillez vous reconnecter");
    }
}
