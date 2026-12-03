package com.turontechnologies.tcoop.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.turontechnologies.tcoop.member.MemberRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Until someone replaces a password they were given with their own, the only things they can do
 * are choose it, log out, and load what the "choose a password" screen shows.
 */
public class PasswordChangeGateFilter extends OncePerRequestFilter {

  private final MemberRepository memberRepository;
  private final ObjectMapper objectMapper;

  public PasswordChangeGateFilter(MemberRepository memberRepository, ObjectMapper objectMapper) {
    this.memberRepository = memberRepository;
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (isAllowed(request)
        || authentication == null
        || !(authentication.getPrincipal() instanceof String memberId)
        || !memberRepository.findById(memberId).map(m -> m.isMustChangePassword()).orElse(false)) {
      filterChain.doFilter(request, response);
      return;
    }
    response.setStatus(403);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(
        response.getWriter(),
        Map.of("error", "Please choose your own password first.", "passwordChangeRequired", true));
  }

  static boolean isAllowed(HttpServletRequest request) {
    String path = request.getRequestURI();
    String method = request.getMethod();
    return "OPTIONS".equals(method)
        || path.startsWith("/api/v1/auth/")
        || path.equals("/api/health")
        || path.equals("/api/v1/profile/first-password")
        || path.equals("/api/v1/profile/password")
        || path.startsWith("/api/v1/push-tokens")
        || ("GET".equals(method) && path.matches("/api/v1/cooperatives/[^/]+/branding"));
  }
}