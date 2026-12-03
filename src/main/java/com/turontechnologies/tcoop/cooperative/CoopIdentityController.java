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
import org.springframework.web.bind.annotation.RestController;

/** A co-op's short code and brand colour, and finding a co-op by its code before logging in. */
@RestController
public class CoopIdentityController {

  private final CooperativeRepository cooperativeRepository;
  private final MemberRepository memberRepository;
  private final CoopPermissions coopPermissions;
  private final AuditLogService auditLogService;

  public CoopIdentityController(
      CooperativeRepository cooperativeRepository,
      MemberRepository memberRepository,
      CoopPermissions coopPermissions,
      AuditLogService auditLogService) {
    this.cooperativeRepository = cooperativeRepository;
    this.memberRepository = memberRepository;
    this.coopPermissions = coopPermissions;
    this.auditLogService = auditLogService;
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

  /** Another co-op's ID counts too: either one finds a co-op, so they must never clash. */
  private boolean isTaken(String code, String ownId) {
    return cooperativeRepository
            .findFirstByShortCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(ownId))
            .isPresent()
        || cooperativeRepository.findFirstByIdIgnoreCase(code).filter(other -> !other.getId().equals(ownId)).isPresent();
  }

  private static ResponseEntity<?> codeTaken() {
    return ResponseEntity.status(409)
        .body(Map.of("error", "Another co-operative already uses that short code. Please choose another."));
  }
}