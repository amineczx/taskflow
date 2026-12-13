package com.amine.taskflow.member.dto;

/** The only response that carries the token: it is not stored and cannot be shown again. */
public record CreatedInvitationResponse(InvitationResponse invitation, String token) {
}
