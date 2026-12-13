package com.amine.taskflow.member.dto;

import com.amine.taskflow.member.Role;
import java.time.Instant;

public record MemberResponse(Long userId, String username, String email, Role role, Instant joinedAt) {
}
