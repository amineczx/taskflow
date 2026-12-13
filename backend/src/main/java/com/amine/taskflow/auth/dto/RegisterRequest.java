package com.amine.taskflow.auth.dto;

import com.amine.taskflow.common.validation.Password;
import com.amine.taskflow.common.validation.Username;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Username String username,
        @NotBlank @Password String password) {
}
