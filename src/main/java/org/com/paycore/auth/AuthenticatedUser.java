package org.com.paycore.auth;


/** Lightweight principal stored in the SecurityContext after JWT validation. */
public record AuthenticatedUser(Long id, String email) {}
