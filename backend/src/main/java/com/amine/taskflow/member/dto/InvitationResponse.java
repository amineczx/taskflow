package com.amine.taskflow.member.dto;

import com.amine.taskflow.member.InvitationStatus;
import com.amine.taskflow.member.Role;
import java.time.Instant;

public record InvitationResponse(Long id, String email, Role role, InvitationStatus status, Instant expiresAt,
        Instant createdAt) {
}
