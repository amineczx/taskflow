package com.amine.taskflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.amine.taskflow.common.config.AppProperties;
import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.security.SecureTokens;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    @Mock
    private RefreshTokenRepository tokens;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt("x".repeat(32), "taskflow", Duration.ofMinutes(15), Duration.ofDays(7)),
                new AppProperties.Cors(List.of("http://localhost:4200")),
                new AppProperties.LoginRateLimit(5, Duration.ofMinutes(1)), Duration.ofDays(7));
        service = new RefreshTokenService(tokens, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void anIssuedTokenIsStoredHashedForSevenDays() {
        String token = service.issue(1L);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(tokens).save(saved.capture());
        assertThat(saved.getValue().getTokenHash()).isEqualTo(SecureTokens.hash(token)).isNotEqualTo(token);
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(7)));
    }

    @Test
    void replayingARotatedTokenRevokesEverySession() {
        RefreshToken used = new RefreshToken(1L, SecureTokens.hash("old"), NOW.plusSeconds(60));
        used.revoke(RevocationReason.ROTATED, NOW.minusSeconds(60));
        when(tokens.findByTokenHash(SecureTokens.hash("old"))).thenReturn(Optional.of(used));

        assertThatThrownBy(() -> service.rotate("old")).isInstanceOf(ApiException.class);

        verify(tokens).revokeAll(1L, RevocationReason.REUSE_DETECTED, NOW);
        verify(tokens, never()).save(any());
    }

    @Test
    void replayingALoggedOutTokenLeavesTheOtherSessions() {
        RefreshToken loggedOut = new RefreshToken(1L, SecureTokens.hash("old"), NOW.plusSeconds(60));
        loggedOut.revoke(RevocationReason.LOGOUT, NOW.minusSeconds(60));
        when(tokens.findByTokenHash(SecureTokens.hash("old"))).thenReturn(Optional.of(loggedOut));

        assertThatThrownBy(() -> service.rotate("old")).isInstanceOf(ApiException.class);

        verify(tokens, never()).revokeAll(any(), any(), any());
    }
}
