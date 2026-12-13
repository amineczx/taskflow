package com.amine.taskflow.user;

/** Published before an account is deleted; a listener may veto it by throwing. */
public record AccountDeletionEvent(Long userId) {
}
