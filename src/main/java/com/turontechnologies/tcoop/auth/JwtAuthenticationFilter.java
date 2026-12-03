package com.turontechnologies.tcoop.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Reads "Authorization: Bearer <token>", and if it's a valid JWT, sets the
 * SecurityContext so downstream code can rely on
 * SecurityContextHolder.getContext().getAuthentication(). Requests with no
 * (or an invalid) token simply proceed unauthenticated — SecurityConfig is
 * what actually decides which endpoints require authentication.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  /** Request attribute: the phone's id, when the session was opened on a set-up phone. */
  static final String DEVICE_ATTRIBUTE = JwtAuthenticationFilter.class.getName() + ".device";

  private final JwtService jwtService;
  private final TrustedDeviceRepository deviceRepository;

  public JwtAuthenticationFilter(JwtService jwtService, TrustedDeviceRepository deviceRepository) {
    this.jwtService = jwtService;
    this.deviceRepository = deviceRepository;
  }

  /** A phone that was removed or replaced loses its session straight away, not when it expires. */
  private boolean stillAllowed(JwtService.Session session) {
    if (session.deviceId() == null) return true;
    return deviceRepository
        .findById(java.util.UUID.fromString(session.deviceId()))
        .filter(device -> device.isActive() && device.getMemberId().equals(session.memberId()))
        .isPresent();
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String header = request.getHeader("Authorization");

    if (header != null && header.startsWith("Bearer ")) {
      String token = header.substring("Bearer ".length());
      Optional<JwtService.Session> session = jwtService.parseSession(token).filter(this::stillAllowed);

      if (session.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
        var authentication =
            new UsernamePasswordAuthenticationToken(
                session.get().memberId(), null, List.of(new SimpleGrantedAuthority("ROLE_AUTHENTICATED")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        request.setAttribute(DEVICE_ATTRIBUTE, session.get().deviceId());
      }
    }

    filterChain.doFilter(request, response);
  }
}
