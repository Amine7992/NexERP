package com.nexerp.audit.domain;

public enum SecurityEventType {
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    PASSWORD_CHANGED,
    TOKEN_REFRESHED,
    TOKEN_REUSE_DETECTED,
    ACCESS_DENIED,
    ACCOUNT_LOCKED
}
