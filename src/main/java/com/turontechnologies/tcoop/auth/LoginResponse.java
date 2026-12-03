package com.turontechnologies.tcoop.auth;

/** {@code setupPass} lets the phone app set a PIN; {@code deviceToken} remembers a computer. */
public record LoginResponse(String token, MemberDto member, String setupPass, String deviceToken) {}
