package com.turontechnologies.tcoop.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** A code emailed to someone whose password was right, waiting to be typed in. */
@Entity
@Table(name = "login_challenges")
public class LoginChallenge {

  @Id private UUID id;

  @Column(name = "member_id")
  private String memberId;

  @Column(name = "code_hash")
  private String codeHash;

  private int attempts;
  private boolean used;

  @Column(name = "expires_at")
  private LocalDateTime expiresAt;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  protected LoginChallenge() {
    // JPA
  }

  public LoginChallenge(String memberId, String codeHash, int validMinutes) {
    this.id = UUID.randomUUID();
    this.memberId = memberId;
    this.codeHash = codeHash;
    this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    this.expiresAt = createdAt.plusMinutes(validMinutes);
  }

  public UUID getId() {
    return id;
  }

  public String getMemberId() {
    return memberId;
  }

  public String getCodeHash() {
    return codeHash;
  }
}
