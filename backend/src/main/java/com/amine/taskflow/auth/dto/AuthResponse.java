package com.amine.taskflow.auth.dto;

import com.amine.taskflow.user.dto.UserResponse;

/** {@code expiresIn} is the lifetime of the access token, in seconds. */
public record AuthResponse(String accessToken, String refreshToken, long expiresIn, UserResponse user) {
}
