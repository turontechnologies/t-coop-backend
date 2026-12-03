package com.turontechnologies.tcoop.auth;

import jakarta.validation.constraints.NotBlank;

/**
 * {@code deviceToken}: from a remembered computer, to skip the email code. {@code cooperativeId}:
 * sent when logging in from one co-op's own page or app setup.
 */
public record LoginRequest(
    @NotBlank String membershipId,
    @NotBlank String password,
    Boolean keepLoggedIn,
    String deviceToken,
    String cooperativeId) {}
