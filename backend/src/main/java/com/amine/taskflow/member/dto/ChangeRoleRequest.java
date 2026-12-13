package com.amine.taskflow.member.dto;

import com.amine.taskflow.member.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull Role role) {
}
