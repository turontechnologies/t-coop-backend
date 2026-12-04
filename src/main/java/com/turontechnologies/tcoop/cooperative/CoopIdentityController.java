package com.turontechnologies.tcoop.cooperative;

import com.turontechnologies.tcoop.audit.AuditLogService;
import com.turontechnologies.tcoop.coopstaff.CoopPermissions;
import com.turontechnologies.tcoop.member.Member;
import com.turontechnologies.tcoop.member.MemberRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** A co-op's short code and brand colour, and finding a co-op by its code before logging in. */
@RestController
public class CoopIdentityController {

  private final CooperativeRepository cooperativeRepository;
  private final MemberRepository memberRepository;
  private final CoopPermissions coopPermissions;
  private final AuditLogService auditLogService;
  private final CoopShortCodes shortCodes;

  public CoopIdentityController(
      CooperativeRepository cooperativeRepository,
      MemberRepository memberRepository,
      CoopPermissions coopPermissions,
      AuditLogService auditLogService,
      CoopShortCodes shortCodes) {
    this.cooperativeRepository = cooperativeRepository;
    this.memberRepository = memberRepository;
    this.coopPermissions = coopPermissions;
    this.auditLogService = auditLogService;
    this.shortCodes = shortCodes;
  }

  public record IdentityRequest(String shortCode, String brandColor) {}

  /** Only what a login screen needs to look like the co-op's own. */
  public record PublicIdentity(String id, String name, String logoUrl, String shortCode, String brandColor) {}

  /**
   * Public (under /auth/**): the co-op with exactly this short code or co-op ID. Exact matches
   * only, so nobody can list every co-op on the platform from here.
   */
  @GetMapping("/api/v1/auth/cooperatives/{code}")
  public ResponseEntity<?> find(@PathVariable String code) {
    String wanted = code.trim();
    Cooperative coop =
        cooperativeRepository
            .findFirstByShortCodeIgnoreCase(wanted)
            .or(() -> cooperativeRepository.findFirstByIdIgnoreCase(wanted))
            .filter(found -> !"Disabled".equals(found.getStatus()))
            .orElse(null);
    if (coop == null) {
      return ResponseEntity.status(404)
          .body(Map.of("error", "We couldn't find a co-operative with that code. Check it and try again."));
    }
    return ResponseEntity.ok(
        new PublicIdentity(
            coop.getId(), coop.getName(), coop.getLogoUrl(), coop.getShortCode(), coop.getBrandColor()));
  }

  /** Empty values clear the code or go back to the T-Coop green. */
  @PutMapping("/api/v1/cooperatives/{id}/branding")
  public ResponseEntity<?> update(
      Authentication authentication,
      @PathVariable String id,
      @RequestBody IdentityRequest request,
      HttpServletRequest httpRequest) {
    Member caller = memberRepository.findById((String) authentication.getPrincipal()).orElse(null);
    if (caller == null) return ResponseEntity.status(401).body(Map.of("error", "Member no longer exists"));
    if (!"super_admin".equals(caller.getRole())
        && !(id.equals(caller.getCooperativeId())
            && coopPermissions.allows(caller, id, "Settings", "Co-operative Settings", true))) {
      return ResponseEntity.status(403)
          .body(Map.of("error", "You don't have permission to change this co-operative's settings"));
    }
    Cooperative coop = cooperativeRepository.findById(id).orElse(null);
    if (coop == null) return ResponseEntity.status(404).body(Map.of("error", "We couldn't find that co-operative"));

    String code = CoopIdentityRules.clean(request.shortCode());
    String color = CoopIdentityRules.clean(request.brandColor());
    String problem = CoopIdentityRules.codeProblem(code);
    if (problem == null) problem = CoopIdentityRules.colorProblem(color);
    if (problem != null) return ResponseEntity.badRequest().body(Map.of("error", problem));
    if (code != null && isTaken(code, id)) return codeTaken();

    coop.setIdentity(code, color);
    try {
      cooperativeRepository.saveAndFlush(coop);
    } catch (DataIntegrityViolationException e) {
      // Two co-ops chose the same code at the same moment; the database let only one have it.
      return codeTaken();
    }
    auditLogService.log(
        caller.getId(), caller.getRole(), "Settings", "Update", "Short code and colour", "Success", httpRequest);
    return ResponseEntity.ok(CooperativeBrandingDto.from(coop));
  }

  private boolean isTaken(String code, String ownId) {
    return shortCodes.isTaken(code, ownId);
  }

  /** What the short code box shows while someone types: a problem, or null when the code is free. */
  public record CodeCheck(String code, String problem) {}

  /**
   * For the super admin, or a co-op admin checking a code for their own co-op. With {@code name}
   * and no {@code code}, it suggests a free code made from the name.
   */
  @GetMapping("/api/v1/short-codes/check")
  public ResponseEntity<?> check(
      Authentication authentication,
      @RequestParam(required = false) String code,
      @RequestParam(required = false) String name,
      @RequestParam(required = false) String cooperativeId) {
    Member caller = memberRepository.findById((String) authentication.getPrincipal()).orElse(null);
    if (caller == null) return ResponseEntity.status(401).body(Map.of("error", "Member no longer exists"));
    boolean superAdmin = "super_admin".equals(caller.getRole());
    if (!superAdmin
        && !(cooperativeId != null
            && cooperativeId.equals(caller.getCooperativeId())
            && coopPermissions.allows(caller, cooperativeId, "Settings", "Co-operative Settings", true))) {
      return ResponseEntity.status(403).body(Map.of("error", "You don't have permission to do this"));
    }
    String cleaned = CoopIdentityRules.clean(code);
    if (cleaned == null) {
      if (name == null || name.isBlank()) return ResponseEntity.ok(new CodeCheck(null, null));
      return ResponseEntity.ok(new CodeCheck(shortCodes.firstFree(name, cooperativeId), null));
    }
    String problem = CoopIdentityRules.codeProblem(cleaned);
    if (problem == null && isTaken(cleaned, cooperativeId)) {
      problem = "Another co-operative already uses that short code. Please choose another.";
    }
    return ResponseEntity.ok(new CodeCheck(cleaned, problem));
  }

  private static ResponseEntity<?> codeTaken() {
    return ResponseEntity.status(409)
        .body(Map.of("error", "Another co-operative already uses that short code. Please choose another."));
  }
}