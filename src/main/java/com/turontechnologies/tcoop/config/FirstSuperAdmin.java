package com.turontechnologies.tcoop.config;

import com.turontechnologies.tcoop.member.Member;
import com.turontechnologies.tcoop.member.MemberRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Makes the first super admin on a new server from FIRST_ADMIN_EMAIL and FIRST_ADMIN_PASSWORD.
 * Does nothing once any super admin can log in, so it's safe to leave the settings in place, and
 * it never changes an account that already exists.
 */
@Component
public class FirstSuperAdmin implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(FirstSuperAdmin.class);

  private final MemberRepository memberRepository;
  private final PasswordEncoder passwordEncoder;
  private final String email;
  private final String password;
  private final String name;

  public FirstSuperAdmin(
      MemberRepository memberRepository,
      PasswordEncoder passwordEncoder,
      @Value("${app.first-admin.email:}") String email,
      @Value("${app.first-admin.password:}") String password,
      @Value("${app.first-admin.name:Platform Admin}") String name) {
    this.memberRepository = memberRepository;
    this.passwordEncoder = passwordEncoder;
    this.email = email.trim().toLowerCase(Locale.ROOT);
    this.password = password;
    this.name = name.isBlank() ? "Platform Admin" : name.trim();
  }

  @Override
  public void run(ApplicationArguments args) {
    boolean someoneCanLogIn =
        memberRepository.findAllByRoleOrderByInvitedAtDesc("super_admin").stream()
            .anyMatch(admin -> "Active".equals(admin.getStatus())
                && admin.getPasswordHash() != null
                && admin.getPasswordHash().startsWith("$2"));
    if (someoneCanLogIn) return;
    if (email.isEmpty() || password.isEmpty()) {
      log.warn("No super admin can log in. Set FIRST_ADMIN_EMAIL and FIRST_ADMIN_PASSWORD, then restart.");
      return;
    }
    if (password.length() < 12) {
      log.error("FIRST_ADMIN_PASSWORD must have at least 12 characters. No super admin was made.");
      return;
    }
    if (memberRepository.findByEmail(email).isPresent()) {
      log.error("FIRST_ADMIN_EMAIL already belongs to an account. No super admin was made.");
      return;
    }
    String id = null;
    for (int number = 1; id == null; number++) {
      String candidate = String.format("SA-%04d", number);
      if (!memberRepository.existsById(candidate)) id = candidate;
    }
    String[] parts = name.split("\\s+", 2);
    memberRepository.save(
        new Member(
            id, null, "super_admin", passwordEncoder.encode(password), parts[0],
            parts.length > 1 ? parts[1] : "", email));
    log.info("Made the first super admin, {} ({}). They log in with that email.", id, email);
  }
}