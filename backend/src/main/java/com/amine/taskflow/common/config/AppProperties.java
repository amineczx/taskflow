package com.amine.taskflow.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app")
public record AppProperties(@Valid @NotNull Jwt jwt, @Valid @NotNull Cors cors,
        @Valid @NotNull LoginRateLimit loginRateLimit,
        @NotNull Duration invitationTtl) {

    public record Jwt(
            @NotBlank @Size(min = 32, message = "JWT_SECRET must be at least 32 characters long") String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl,
            @NotNull Duration refreshTokenTtl) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    public record LoginRateLimit(@Positive int maxAttempts, @NotNull Duration window) {
    }
}
