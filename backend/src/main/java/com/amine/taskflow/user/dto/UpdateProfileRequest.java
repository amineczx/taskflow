package com.amine.taskflow.user.dto;

import com.amine.taskflow.common.validation.Username;
import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(@NotBlank @Username String username) {
}
