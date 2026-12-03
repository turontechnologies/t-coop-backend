package com.turontechnologies.tcoop.member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "members")
public class Member {

  @Id
  private String id;

  /** Optional typed-in second ID (e.g. a staff or old register number), unique within a co-op. */
  @Column(name = "alternative_id")
  private String alternativeId;

  @Column(name = "cooperative_id")
  private String cooperativeId;

  private String role;

  @Column(name = "password_hash")
  private String passwordHash;

  @Column(name = "first_name")
  private String firstName;

  @Column(name = "last_name")
  private String lastName;

  @Column(name = "other_name")
  private String otherName;

  private String email;

  private String phone;

  private String gender;

  private String nin;

  @Column(name = "home_address")
  private String homeAddress;

  private String country;

  private String state;

  private String city;

  private String facebook;

  private String twitter;

  /** A comma-separated list of names, not a single one — a member needs at least the co-op's own
   * configured minimum (Cooperative.minGuarantors), enforced in CooperativeController.addMember,
   * not a related table since a guarantor is just a name on file, nothing more structured. */
  private String guarantor;

  @Column(name = "next_of_kin_name")
  private String nextOfKinName;

  @Column(name = "next_of_kin_phone")
  private String nextOfKinPhone;

  @Column(name = "next_of_kin_email")
  private String nextOfKinEmail;

  @Column(name = "next_of_kin_relationship")
  private String nextOfKinRelationship;

  @Column(name = "next_of_kin_authority_level")
  private String nextOfKinAuthorityLevel;

  @Column(name = "bank_code")
  private String bankCode;

  @Column(name = "account_number")
  private String accountNumber;

  @Column(name = "account_name")
  private String accountName;

  @Column(name = "avatar_url")
  private String avatarUrl;

  private String status;

  @Column(name = "must_change_password")
  private boolean mustChangePassword;

  /** Only ever set for role "support" (platform staff) — see PlatformRole. */
  @Column(name = "platform_role_id")
  private UUID platformRoleId;

  /**
   * Only ever set for a "member" invited under a co-op-scoped custom role — see
   * CoopRole. Null
   * for every ordinary member/admin/super_admin/support account.
   */
  @Column(name = "coop_role_id")
  private UUID coopRoleId;

  /** When the member joined, set by the database. Used for "member for at least N months". */
  @Column(name = "created_at", insertable = false, updatable = false)
  private java.time.LocalDateTime createdAt;

  public java.time.LocalDateTime getCreatedAt() {
    return createdAt;
  }

  @Column(name = "invite_token")
  private String inviteToken;

  @Column(name = "invite_token_expires_at")
  private LocalDateTime inviteTokenExpiresAt;

  @Column(name = "invited_at")
  private LocalDateTime invitedAt;

  @Column(name = "accepted_at")
  private LocalDateTime acceptedAt;

  protected Member() {
    // JPA
  }

  /**
   * Creates a new member row — used when a super admin onboards a co-op's first
   * admin.
   */
  public Member(
      String id,
      String cooperativeId,
      String role,
      String passwordHash,
      String firstName,
      String lastName,
      String email) {
    this.id = id;
    this.cooperativeId = cooperativeId;
    this.role = role;
    this.passwordHash = passwordHash;
    this.firstName = firstName;
    this.lastName = lastName;
    this.email = email;
    this.status = "Active";
  }

  public String getId() {
    return id;
  }

  public String getCooperativeId() {
    return cooperativeId;
  }

  public String getRole() {
    return role;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public String getFullName() {
    return firstName + " " + lastName;
  }

  public String getOtherName() {
    return otherName;
  }

  public String getEmail() {
    return email;
  }

  public String getPhone() {
    return phone;
  }

  public String getGender() {
    return gender;
  }

  public String getNin() {
    return nin;
  }

  public String getHomeAddress() {
    return homeAddress;
  }

  public String getCountry() {
    return country;
  }

  public String getState() {
    return state;
  }

  public String getCity() {
    return city;
  }

  public String getFacebook() {
    return facebook;
  }

  public String getTwitter() {
    return twitter;
  }

  public String getAlternativeId() {
    return alternativeId;
  }

  public void setAlternativeId(String alternativeId) {
    this.alternativeId = alternativeId == null || alternativeId.isBlank() ? null : alternativeId.trim();
  }

  public String getGuarantor() {
    return guarantor;
  }

  public String getNextOfKinName() {
    return nextOfKinName;
  }

  public String getNextOfKinPhone() {
    return nextOfKinPhone;
  }

  public String getNextOfKinEmail() {
    return nextOfKinEmail;
  }

  public String getNextOfKinRelationship() {
    return nextOfKinRelationship;
  }

  public String getNextOfKinAuthorityLevel() {
    return nextOfKinAuthorityLevel;
  }

  public String getBankCode() {
    return bankCode;
  }

  public String getAccountNumber() {
    return accountNumber;
  }

  public String getAccountName() {
    return accountName;
  }

  public String getAvatarUrl() {
    return avatarUrl;
  }

  public void setAvatarUrl(String avatarUrl) {
    this.avatarUrl = avatarUrl;
  }

  public String getStatus() {
    return status;
  }

  /**
   * Applies a self-service profile edit — never touches
   * id/role/passwordHash/status.
   */
  public void updateProfile(
      String firstName,
      String lastName,
      String otherName,
      String gender,
      String phone,
      String email,
      String nin,
      String homeAddress,
      String country,
      String state,
      String city,
      String facebook,
      String twitter,
      String guarantor,
      String nextOfKinName,
      String nextOfKinPhone,
      String nextOfKinEmail,
      String nextOfKinRelationship,
      String nextOfKinAuthorityLevel,
      String bankCode,
      String accountNumber,
      String accountName) {
    this.firstName = firstName;
    this.lastName = lastName;
    this.otherName = otherName;
    this.gender = gender;
    this.phone = phone;
    this.email = email;
    this.nin = nin;
    this.homeAddress = homeAddress;
    this.country = country;
    this.state = state;
    this.city = city;
    this.facebook = facebook;
    this.twitter = twitter;
    this.guarantor = guarantor;
    this.nextOfKinName = nextOfKinName;
    this.nextOfKinPhone = nextOfKinPhone;
    this.nextOfKinEmail = nextOfKinEmail;
    this.nextOfKinRelationship = nextOfKinRelationship;
    this.nextOfKinAuthorityLevel = nextOfKinAuthorityLevel;
    this.bankCode = bankCode;
    this.accountNumber = accountNumber;
    this.accountName = accountName;
  }

  /** Choosing any new password also ends the "choose your own password" step. */
  public void changePassword(String newPasswordHash) {
    this.passwordHash = newPasswordHash;
    this.mustChangePassword = false;
  }

  public boolean isMustChangePassword() {
    return mustChangePassword;
  }

  /** For a password someone was given rather than chose. */
  public void requirePasswordChange() {
    this.mustChangePassword = true;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  /**
   * Only ever called from super-admin/admin co-op-member management — a member's
   * own
   * self-service profile edit never touches this.
   */
  public void setRole(String role) {
    this.role = role;
  }

  public UUID getPlatformRoleId() {
    return platformRoleId;
  }

  public void setPlatformRoleId(UUID platformRoleId) {
    this.platformRoleId = platformRoleId;
  }

  public UUID getCoopRoleId() {
    return coopRoleId;
  }

  public void setCoopRoleId(UUID coopRoleId) {
    this.coopRoleId = coopRoleId;
  }

  public String getInviteToken() {
    return inviteToken;
  }

  public LocalDateTime getInviteTokenExpiresAt() {
    return inviteTokenExpiresAt;
  }

  public LocalDateTime getInvitedAt() {
    return invitedAt;
  }

  public LocalDateTime getAcceptedAt() {
    return acceptedAt;
  }

  /**
   * Creates an unaccepted platform-staff invite row — status stays "Invited"
   * (login-blocked;
   * see AuthController) until acceptInvite is called. passwordHash is a random,
   * unusable
   * placeholder the invitee could never know, not a nullable column.
   */
  public static Member invitePlatformStaff(
      String id, String email, UUID platformRoleId, String placeholderPasswordHash) {
    Member member = new Member(id, null, "support", placeholderPasswordHash, "", "", email);
    member.status = "Invited";
    member.platformRoleId = platformRoleId;
    member.invitedAt = LocalDateTime.now();
    return member;
  }

  public void setInviteToken(String token, LocalDateTime expiresAt) {
    this.inviteToken = token;
    this.inviteTokenExpiresAt = expiresAt;
  }

  /** Turns an unaccepted invite into a real, loginable account. */
  public void acceptInvite(String firstName, String lastName, String passwordHash) {
    this.firstName = firstName;
    this.lastName = lastName;
    this.passwordHash = passwordHash;
    this.status = "Active";
    this.acceptedAt = LocalDateTime.now();
    this.inviteToken = null;
    this.inviteTokenExpiresAt = null;
  }
}
