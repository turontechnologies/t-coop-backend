package com.turontechnologies.tcoop.auth;

import com.turontechnologies.tcoop.cooperative.Cooperative;
import com.turontechnologies.tcoop.member.Member;
import java.time.LocalDate;
import java.util.List;

/** Matches the `member` shape in api-contracts.md §1. */
public record MemberDto(
    String id,
    String name,
    String email,
    String role,
    String roleName,
    String avatarUrl,
    String cooperativeId,
    Boolean subscriptionActive,
    LocalDate subscriptionExpiresAt,
    List<String> permissionModules,
    /** True until they replace a password they were given with their own. */
    boolean mustChangePassword) {

  /**
   * {@code coop} should be the caller's own co-operative when {@code member.role} is
   * {@code "admin"} — {@code subscriptionActive}/{@code subscriptionExpiresAt} are only ever
   * populated in that case, null otherwise, so the frontend only shows a renewal banner to the
   * one role that can act on it. {@code permissionModules} is non-null for a platform-staff
   * member (role {@code "support"}, resolved from their PlatformRole) and for a co-op-scoped
   * staff member (role stays {@code "member"} but {@code coopRoleId} is set, resolved from their
   * CoopRole) — the frontend uses it to filter which nav items that member sees. Null here just
   * means "not a role-restricted staff member," not "no permissions."
   */
  public static MemberDto from(Member member, Cooperative coop) {
    return from(member, coop, null);
  }

  public static MemberDto from(Member member, Cooperative coop, List<String> permissionModules) {
    return from(member, coop, permissionModules, null);
  }

  public static MemberDto from(
      Member member, Cooperative coop, List<String> permissionModules, String roleName) {
    boolean isAdmin = "admin".equals(member.getRole()) && coop != null;
    return new MemberDto(
        member.getId(),
        member.getFullName(),
        member.getEmail(),
        member.getRole(),
        roleName,
        member.getAvatarUrl(),
        member.getCooperativeId(),
        isAdmin ? coop.hasActiveSubscription() : null,
        isAdmin ? coop.getSubscriptionExpiresAt() : null,
        permissionModules,
        member.isMustChangePassword());
  }
}
