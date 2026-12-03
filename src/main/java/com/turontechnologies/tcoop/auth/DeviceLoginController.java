package com.turontechnologies.tcoop.auth;

import com.turontechnologies.tcoop.member.Member;
import com.turontechnologies.tcoop.member.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The email code step, and the one phone each person logs in on with a PIN, fingerprint or face. */
@RestController
public class DeviceLoginController {

  /** Proves the PIN, fingerprint or face was checked moments ago, for a money request. */
  static final String APPROVAL_PASS = "money-request";

  private static final int MAX_PIN_TRIES = 5;
  private static final Logger log = LoggerFactory.getLogger(DeviceLoginController.class);

  private final LoginService loginService;
  private final TrustedDeviceRepository deviceRepository;
  private final MemberRepository memberRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final EmailService emailService;
  private final JdbcTemplate jdbcTemplate;

  public DeviceLoginController(
      LoginService loginService,
      TrustedDeviceRepository deviceRepository,
      MemberRepository memberRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      EmailService emailService,
      JdbcTemplate jdbcTemplate) {
    this.loginService = loginService;
    this.deviceRepository = deviceRepository;
    this.memberRepository = memberRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.emailService = emailService;
    this.jdbcTemplate = jdbcTemplate;
  }

  public record CodeRequest(
      @NotNull UUID challengeId, @NotBlank String code, boolean rememberDevice) {}

  public record SetupRequest(@NotBlank String setupPass, @NotBlank String pin, String name) {}

  /** Either the PIN, or the key the phone only releases after a fingerprint or face check. */
  public record Unlock(
      @NotNull UUID deviceId, @NotBlank String secret, String pin, String biometricKey) {}

  public record PinChange(@NotNull @Valid Unlock unlock, @NotBlank String newPin) {}

  public record BiometricChange(@NotNull @Valid Unlock unlock, boolean enabled) {}

  public record PhoneView(
      UUID id, String name, LocalDateTime addedAt, LocalDateTime lastUsedAt) {}

  @PostMapping("/api/v1/auth/login/verify")
  public ResponseEntity<?> verify(
      @Valid @RequestBody CodeRequest request, HttpServletRequest httpRequest) {
    return loginService.verifyCode(
        request.challengeId(), request.code(), request.rememberDevice(), httpRequest);
  }

  /** Makes this the person's only phone. Any earlier one is signed out at once. */
  @PostMapping("/api/v1/auth/phone/setup")
  public ResponseEntity<?> setUp(
      @Valid @RequestBody SetupRequest request, HttpServletRequest httpRequest) {
    Member member =
        jwtService
            .parsePass(request.setupPass(), LoginService.SETUP_PASS)
            .flatMap(memberRepository::findById)
            .orElse(null);
    if (member == null) return error(400, "The setup took too long. Please log in again.");
    ResponseEntity<?> problem = loginService.standingProblem(member);
    if (problem != null) return problem;
    String pinProblem = PinRules.problem(request.pin());
    if (pinProblem != null) return error(400, pinProblem);

    removePhones(member.getId());
    String secret = DeviceSecrets.create();
    String name =
        request.name() == null || request.name().isBlank() ? "Phone" : request.name().trim();
    if (name.length() > 100) name = name.substring(0, 100);
    TrustedDevice phone =
        deviceRepository.save(
            new TrustedDevice(
                member.getId(),
                TrustedDevice.PHONE,
                name,
                DeviceSecrets.hash(secret),
                passwordEncoder.encode(request.pin()),
                null));
    try {
      emailService.sendAccountChangeEmail(
          member.getEmail(),
          member.getFullName(),
          "A phone was set up for your account",
          "New phone set up",
          "Your T-Cooperative account was just set up on a phone. Any phone you used before has been"
              + " signed out. If this wasn't you, change your password now and remove the phone in"
              + " Settings on the website.",
          Map.of("Phone", name));
    } catch (RuntimeException e) {
      log.warn("Couldn't email {} about their new phone: {}", member.getId(), e.getMessage());
    }
    LoginResponse session =
        loginService.open(member, phone.getId().toString(), null, null, httpRequest);
    return ResponseEntity.ok(
        Map.of(
            "token", session.token(),
            "member", session.member(),
            "deviceId", phone.getId(),
            "secret", secret));
  }

  @PostMapping("/api/v1/auth/phone/login")
  public ResponseEntity<?> login(
      @Valid @RequestBody Unlock request, HttpServletRequest httpRequest) {
    Checked checked = check(request);
    if (checked.error() != null) return checked.error();
    return ResponseEntity.ok(
        loginService.open(
            checked.member(), checked.phone().getId().toString(), null, null, httpRequest));
  }

  /** Asked for again just before a withdrawal or loan request (see MoneyRequestInterceptor). */
  @PostMapping("/api/v1/auth/phone/approve")
  public ResponseEntity<?> approve(@Valid @RequestBody Unlock request) {
    Checked checked = check(request);
    if (checked.error() != null) return checked.error();
    return ResponseEntity.ok(
        Map.of(
            "approval",
            jwtService.generatePass(checked.phone().getId().toString(), APPROVAL_PASS, 2)));
  }

  @PostMapping("/api/v1/auth/phone/pin")
  public ResponseEntity<?> changePin(@Valid @RequestBody PinChange request) {
    if (request.unlock().pin() == null) return error(400, "Enter your current PIN");
    String problem = PinRules.problem(request.newPin());
    if (problem != null) return error(400, problem);
    Checked checked = check(request.unlock());
    if (checked.error() != null) return checked.error();
    deviceRepository.changePin(checked.phone().getId(), passwordEncoder.encode(request.newPin()));
    return ResponseEntity.ok(Map.of("message", "PIN changed"));
  }

  /** Turning it on needs the PIN and returns a new key for the phone to lock behind the scan. */
  @PostMapping("/api/v1/auth/phone/biometric")
  public ResponseEntity<?> changeBiometric(@Valid @RequestBody BiometricChange request) {
    if (request.unlock().pin() == null) return error(400, "Enter your PIN");
    Checked checked = check(request.unlock());
    if (checked.error() != null) return checked.error();
    String key = request.enabled() ? DeviceSecrets.create() : null;
    deviceRepository.changeBiometric(
        checked.phone().getId(), key == null ? null : DeviceSecrets.hash(key));
    return ResponseEntity.ok(key == null ? Map.of() : Map.of("biometricKey", key));
  }

  /** The phone forgetting itself when its owner removes the account. Its own key is enough. */
  @PostMapping("/api/v1/auth/phone/forget")
  public ResponseEntity<?> forget(@Valid @RequestBody Unlock request) {
    deviceRepository
        .findById(request.deviceId())
        .filter(
            phone ->
                phone.isActive()
                    && phone.isPhone()
                    && DeviceSecrets.matches(request.secret(), phone.getSecretHash()))
        .ifPresent(phone -> removePhones(phone.getMemberId()));
    return ResponseEntity.ok(Map.of("message", "Phone removed"));
  }

  @GetMapping("/api/v1/profile/phones")
  public List<PhoneView> phones(Authentication authentication) {
    return deviceRepository
        .findAllByMemberIdAndKindAndRevokedFalse(
            (String) authentication.getPrincipal(), TrustedDevice.PHONE)
        .stream()
        .map(
            phone ->
                new PhoneView(
                    phone.getId(), phone.getName(), phone.getCreatedAt(), phone.getLastUsedAt()))
        .toList();
  }

  @DeleteMapping("/api/v1/profile/phones/{id}")
  public ResponseEntity<?> removePhone(Authentication authentication, @PathVariable UUID id) {
    String memberId = (String) authentication.getPrincipal();
    boolean own =
        deviceRepository
            .findById(id)
            .filter(phone -> phone.isPhone() && phone.getMemberId().equals(memberId))
            .isPresent();
    if (!own) return error(404, "We couldn't find that phone");
    removePhones(memberId);
    return ResponseEntity.ok(Map.of("message", "Phone removed"));
  }

  private record Checked(TrustedDevice phone, Member member, ResponseEntity<?> error) {}

  private Checked check(Unlock request) {
    TrustedDevice phone =
        deviceRepository
            .findById(request.deviceId())
            .filter(
                found ->
                    found.isActive()
                        && found.isPhone()
                        && DeviceSecrets.matches(request.secret(), found.getSecretHash()))
            .orElse(null);
    if (phone == null) {
      return failed(
          needsSetup("This phone is no longer set up for your account. Please set it up again."));
    }
    if (request.pin() != null) {
      if (deviceRepository.takePinAttempt(phone.getId(), MAX_PIN_TRIES) == 0) {
        return failed(lock(phone));
      }
      if (!passwordEncoder.matches(request.pin(), phone.getPinHash())) {
        int left = MAX_PIN_TRIES - deviceRepository.pinAttempts(phone.getId());
        if (left <= 0) return failed(lock(phone));
        return failed(
            error(400, "Wrong PIN. You have " + left + (left == 1 ? " try left." : " tries left.")));
      }
    } else if (!DeviceSecrets.matches(request.biometricKey(), phone.getBiometricHash())) {
      return failed(error(400, "We couldn't confirm it's you. Please use your PIN."));
    }
    Member member = memberRepository.findById(phone.getMemberId()).orElse(null);
    if (member == null) return failed(needsSetup("This account no longer exists."));
    ResponseEntity<?> problem = loginService.standingProblem(member);
    if (problem != null) return failed(problem);
    deviceRepository.markUsed(phone.getId(), LocalDateTime.now(ZoneOffset.UTC));
    return new Checked(phone, member, null);
  }

  private ResponseEntity<?> lock(TrustedDevice phone) {
    removePhones(phone.getMemberId());
    return needsSetup(
        "Too many wrong PINs. Log in with your password and an email code to set a new PIN.");
  }

  /** Also stops notifications to it, so a lost phone shows nothing more. */
  private void removePhones(String memberId) {
    deviceRepository.revokeAll(memberId, TrustedDevice.PHONE);
    jdbcTemplate.update("DELETE FROM push_tokens WHERE member_id = ?", memberId);
  }

  private static Checked failed(ResponseEntity<?> error) {
    return new Checked(null, null, error);
  }

  private static ResponseEntity<?> needsSetup(String message) {
    return ResponseEntity.status(410).body(Map.of("error", message, "setupAgain", true));
  }

  private static ResponseEntity<?> error(int status, String message) {
    return ResponseEntity.status(status).body(Map.of("error", message));
  }
}
