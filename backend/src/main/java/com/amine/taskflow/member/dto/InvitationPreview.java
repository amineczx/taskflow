package com.amine.taskflow.member.dto;

import com.amine.taskflow.member.Role;
import java.time.Instant;

public record InvitationPreview(String workspaceName, String email, Role role, Instant expiresAt) {
}
