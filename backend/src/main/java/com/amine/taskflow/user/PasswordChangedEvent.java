package com.amine.taskflow.user;

/** Published inside the transaction that changes a password; the auth feature closes the sessions. */
public record PasswordChangedEvent(Long userId) {
}
