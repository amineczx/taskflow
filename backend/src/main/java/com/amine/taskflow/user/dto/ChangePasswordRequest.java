package com.amine.taskflow.user.dto;

import com.amine.taskflow.common.validation.Password;
import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank @Password String newPassword) {
}
