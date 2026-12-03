package com.turontechnologies.tcoop.auth;

import com.turontechnologies.tcoop.audit.AuditLogService;
import com.turontechnologies.tcoop.cooperative.CoopDefaultPasswordController;
import com.turontechnologies.tcoop.cooperative.Cooperative;
import com.turontechnologies.tcoop.cooperative.CooperativeRepository;
import com.turontechnologies.tcoop.coopstaff.CoopPermissions;
import com.turontechnologies.tcoop.coopstaff.CoopRole;
import com.turontechnologies.tcoop.coopstaff.CoopRoleRepository;
import com.turontechnologies.tcoop.member.Member;
import com.turontechnologies.tcoop.member.MemberRepository;
import com.turontechnologies.tcoop.platformstaff.PlatformRole;
import com.turontechnologies.tcoop.platformstaff.PlatformRoleRepository;
import com.turontechnologies.tcoop.subscription.SubscriptionGrace;
import jakarta.servlet.http.HttpServletRequest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Everything between a right password and an open session: standing checks and the email code. */
@Service
public class LoginService {

  /** Lets a phone be set up shortly after its owner proved who they are. */
  static final String SETUP_PASS = "phone-setup";

  private static final int CODE_MINUTES = 10;
  private static final int MAX_CODE_TRIES = 5;
  private static final int MAX_CODES_PER_15_MINUTES = 5;
  private static final int REMEMBER_DAYS = 30;
  private static final SecureRandom RANDOM = new SecureRandom();

  private static final String ACCOUNT_NOT_ACTIVE =
      "Your account is not active. Please contact your admin for assistance.";
  private static final String COOPERATIVE_DISABLED =
      "Your co-operative has been disabled. Please contact Turon Technologies for assistance.";
  private static final String SUBSCRIPTION_EXPIRED =
      "Your co-operative's subscription has expired. Please contact your co-operative admin.";

  private final CooperativeRepository cooperativeRepository;
  private final PlatformRoleRepository platformRoleRepository;
  private final CoopRoleRepository coopRoleRepository;
  private final SubscriptionGrace subscriptionGrace;
  private final LoginChallengeRepository challengeRepository;
  private final TrustedDeviceRepository deviceRepository;
  private final MemberRepository memberRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final EmailService emailService;
  private final AuditLogService auditLogService;
  private final Set<String> noCodeDomains;

  public LoginService(
      CooperativeRepository cooperativeRepository,
      PlatformRoleRepository platformRoleRepository,
      CoopRoleRepository coopRoleRepository,
      SubscriptionGrace subscriptionGrace,
      LoginChallengeRepository challengeRepository,
      TrustedDeviceRepository deviceRepository,
      MemberRepository memberRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      EmailService emailService,
      AuditLogService auditLogService,
      @Value("${app.login-code.skip-domains:}") String skipDomains) {
    this.cooperativeRepository = cooperativeRepository;
    this.platformRoleRepository = platformRoleRepository;
    this.coopRoleRepository = coopRoleRepository;
    this.subscriptionGrace = subscriptionGrace;
    this.challengeRepository = challengeRepository;
    this.deviceRepository = deviceRepository;
    this.memberRepository = memberRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.emailService = emailService;
    this.auditLogService = auditLogService;
    this.noCodeDomains =
        Stream.of(skipDomains.split(","))
            .map(domain -> domain.trim().toLowerCase(Locale.ROOT))
            .filter(domain -> !domain.isEmpty())
            .collect(Collectors.toSet());
  }

  /** The password was right: open the session, or email a code first. */
  ResponseEntity<?> afterPassword(
      Member member, LoginRequest request, HttpServletRequest httpRequest) {
    // Only checked once the password has proven who's asking, so an anonymous guesser can't use
    // the answer to fish for disabled accounts.
    ResponseEntity<?> problem = standingProblem(member);
    if (problem != null) return problem;
    flagSharedPassword(member, request.password());
    if (request.cooperativeId() != null
        && !request.cooperativeId().isBlank()
        && !request.cooperativeId().equalsIgnoreCase(member.getCooperativeId())) {
      return ResponseEntity.status(403)
          .body(
              Map.of(
                  "error",
                  "This account belongs to a different co-operative. Check the one you chose."));
    }
    if (!canReceiveCode(member)) {
      return ResponseEntity.ok(open(member, null, setupPass(member), null, httpRequest));
    }
    if (isTrustedComputer(member, request.deviceToken())) {
      // No setup pass: a remembered computer isn't enough to add a phone.
      return ResponseEntity.ok(open(member, null, null, null, httpRequest));
    }
    return sendCode(member);
  }

  /**
   * Catches people still on a password many others were given too: their co-op's starting
   * password, or the platform's. Covers accounts made before this check existed.
   */
  private void flagSharedPassword(Member member, String password) {
    if (member.isMustChangePassword()) return;
    boolean shared = CoopDefaultPasswordController.PLATFORM_DEFAULT.equals(password);
    if (!shared && member.getCooperativeId() != null) {
      shared =
          cooperativeRepository
              .findById(member.getCooperativeId())
              .map(coop -> CoopDefaultPasswordController.startingPasswordFor(coop).equals(password))
              .orElse(false);
    }
    if (shared) {
      member.requirePasswordChange();
      memberRepository.save(member);
    }
  }

  private ResponseEntity<?> sendCode(Member member) {
    LocalDateTime since = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(15);
    if (challengeRepository.countByMemberIdAndCreatedAtAfter(member.getId(), since)
        >= MAX_CODES_PER_15_MINUTES) {
      return ResponseEntity.status(429)
          .body(Map.of("error", "Too many codes were sent. Please wait 15 minutes and try again."));
    }
    challengeRepository.cancelAll(member.getId());
    String code = String.valueOf(100000 + RANDOM.nextInt(900000));
    LoginChallenge challenge =
        challengeRepository.save(
            new LoginChallenge(member.getId(), passwordEncoder.encode(code), CODE_MINUTES));
    // Throws EmailDeliveryException (-> 502) when it can't be sent; nobody can continue without it.
    emailService.sendOtpEmail(member.getEmail(), member.getFullName(), code);
    return ResponseEntity.ok(
        Map.of(
            "codeRequired", true,
            "challengeId", challenge.getId(),
            "email", maskEmail(member.getEmail())));
  }

  ResponseEntity<?> verifyCode(
      UUID challengeId, String code, boolean remember, HttpServletRequest httpRequest) {
    LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
    if (challengeRepository.takeAttempt(challengeId, MAX_CODE_TRIES, now) == 0) {
      return badRequest("That code no longer works. Please log in again to get a new one.");
    }
    LoginChallenge challenge = challengeRepository.findById(challengeId).orElseThrow();
    if (!passwordEncoder.matches(code.trim(), challenge.getCodeHash())) {
      return badRequest("That code isn't right. Please check it and try again.");
    }
    if (challengeRepository.markUsed(challengeId) == 0) {
      return badRequest("That code was already used. Please log in again.");
    }
    Member member = memberRepository.findById(challenge.getMemberId()).orElse(null);
    if (member == null) return badRequest("This account no longer exists.");
    ResponseEntity<?> problem = standingProblem(member);
    if (problem != null) return problem;

    String deviceToken = null;
    if (remember) {
      String secret = DeviceSecrets.create();
      TrustedDevice computer =
          deviceRepository.save(
              new TrustedDevice(
                  member.getId(),
                  TrustedDevice.WEB,
                  null,
                  DeviceSecrets.hash(secret),
                  null,
                  now.plusDays(REMEMBER_DAYS)));
      deviceToken = computer.getId() + "." + secret;
    }
    return ResponseEntity.ok(open(member, null, setupPass(member), deviceToken, httpRequest));
  }

  LoginResponse open(
      Member member,
      String deviceId,
      String setupPass,
      String deviceToken,
      HttpServletRequest httpRequest) {
    auditLogService.log(
        member.getId(),
        member.getRole(),
        "Authentication",
        "Login",
        member.getEmail(),
        "Success",
        httpRequest);
    return new LoginResponse(
        jwtService.generateToken(member, deviceId), toDto(member), setupPass, deviceToken);
  }

  private String setupPass(Member member) {
    return jwtService.generatePass(member.getId(), SETUP_PASS, 15);
  }

  private boolean isTrustedComputer(Member member, String deviceToken) {
    if (deviceToken == null) return false;
    String[] parts = deviceToken.split("\\.", 2);
    if (parts.length != 2) return false;
    try {
      return deviceRepository
          .findById(UUID.fromString(parts[0]))
          .filter(
              device ->
                  device.isActive()
                      && !device.isPhone()
                      && device.getMemberId().equals(member.getId())
                      && DeviceSecrets.matches(parts[1], device.getSecretHash()))
          .isPresent();
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  /** False for test accounts with made-up addresses, on servers set up to allow them. */
  private boolean canReceiveCode(Member member) {
    String email = member.getEmail() == null ? "" : member.getEmail().toLowerCase(Locale.ROOT);
    return !noCodeDomains.contains(email.substring(email.lastIndexOf('@') + 1));
  }

  static String maskEmail(String email) {
    int at = email.indexOf('@');
    return at <= 0 ? "your email" : email.charAt(0) + "***" + email.substring(at);
  }

  private static ResponseEntity<?> badRequest(String message) {
    return ResponseEntity.badRequest().body(Map.of("error", message));
  }

  /**
   * Why this person can't log in right now, or null when they can.
   *
   * <p>A disabled co-op locks out everyone tied to it, admin included: only a super admin can
   * re-activate it. A lapsed subscription only locks out members, because the admin still needs to
   * log in to see the renewal banner and pay (see SubscriptionGateFilter).
   */
  ResponseEntity<?> standingProblem(Member member) {
    String problem = null;
    if (!"Active".equals(member.getStatus())) {
      problem = ACCOUNT_NOT_ACTIVE;
    } else if (member.getCooperativeId() != null) {
      Cooperative coop = cooperativeRepository.findById(member.getCooperativeId()).orElse(null);
      if (coop != null && "Disabled".equals(coop.getStatus())) {
        problem = COOPERATIVE_DISABLED;
      } else if (coop != null
          && !"admin".equals(member.getRole())
          && !subscriptionGrace.canOperate(coop)) {
        problem = SUBSCRIPTION_EXPIRED;
      }
    }
    return problem == null ? null : ResponseEntity.status(403).body(Map.of("error", problem));
  }

  MemberDto toDto(Member member) {
    Cooperative coop =
        "admin".equals(member.getRole()) && member.getCooperativeId() != null
            ? cooperativeRepository.findById(member.getCooperativeId()).orElse(null)
            : null;
    List<String> permissionModules;
    String roleName = null;
    if ("support".equals(member.getRole()) && member.getPlatformRoleId() != null) {
      PlatformRole platformRole =
          platformRoleRepository.findById(member.getPlatformRoleId()).orElse(null);
      permissionModules =
          platformRole == null || !"Active".equals(platformRole.getStatus())
              ? List.of()
              : platformRole.getPermissions();
      roleName = platformRole == null ? null : platformRole.getName();
    } else if (member.getCoopRoleId() != null) {
      CoopRole coopRole = coopRoleRepository.findById(member.getCoopRoleId()).orElse(null);
      // A role's own grants plus what every member always keeps (their own savings and loans);
      // an inactive role leaves just that baseline.
      permissionModules =
          CoopPermissions.withBaseline(
              coopRole == null || !"Active".equals(coopRole.getStatus())
                  ? List.of()
                  : coopRole.getPermissions());
      roleName = coopRole == null ? null : coopRole.getName();
    } else {
      permissionModules = null;
    }
    return MemberDto.from(member, coop, permissionModules, roleName);
  }
}
