package com.turontechnologies.tcoop.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * On a set-up phone, asking for a withdrawal or a loan needs the PIN, fingerprint or face again, so
 * someone holding an unlocked phone can't move money. Registered in WebMvcConfig.
 */
@Component
public class MoneyRequestInterceptor implements HandlerInterceptor {

  private final JwtService jwtService;

  public MoneyRequestInterceptor(JwtService jwtService) {
    this.jwtService = jwtService;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws IOException {
    Object deviceId = request.getAttribute(JwtAuthenticationFilter.DEVICE_ATTRIBUTE);
    if (deviceId == null || !"POST".equals(request.getMethod())) return true;
    boolean approved =
        jwtService
            .parsePass(request.getHeader("X-Approval"), DeviceLoginController.APPROVAL_PASS)
            .filter(deviceId::equals)
            .isPresent();
    if (approved) return true;
    response.setStatus(403);
    response.setContentType("application/json");
    response
        .getWriter()
        .write("{\"error\":\"Please confirm with your PIN, fingerprint or face to continue.\"}");
    return false;
  }
}
