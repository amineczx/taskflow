package com.amine.taskflow.auth;

public enum RevocationReason {
    ROTATED,
    LOGOUT,
    PASSWORD_CHANGED,
    REUSE_DETECTED
}
