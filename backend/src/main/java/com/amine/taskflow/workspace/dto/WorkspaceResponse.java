package com.amine.taskflow.workspace.dto;

import com.amine.taskflow.member.Role;
import java.time.Instant;

/** {@code role} is that of the caller. */
public record WorkspaceResponse(Long id, String name, Role role, long memberCount, Instant createdAt) {
}
