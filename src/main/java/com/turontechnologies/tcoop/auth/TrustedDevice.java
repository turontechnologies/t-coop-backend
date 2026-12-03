package com.turontechnologies.tcoop.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

/** A computer that skips the email code, or the one phone someone logs in on with a PIN. */
@Entity
@Table(name = "trusted_devices")
public class TrustedDevice {

  public static final String WEB = "Web";
  public static final String PHONE = "Phone";

  @Id private UUID id;

  @Column(name = "member_id")
  private String memberId;

  private String kind;
  private String name;

  @Column(name = "secret_hash")
  private String secretHash;

  @Column(name = "pin_hash")
  private String pinHash;

  @Column(name = "pin_attempts")
  private int pinAttempts;

  @Column(name = "biometric_hash")
  private String biometricHash;

  private boolean revoked;

  @Column(name = "expires_at")
  private LocalDateTime expiresAt;

  @Column(name = "last_used_at")
  private LocalDateTime lastUsedAt;

  @Column(name = "created_at")
  private LocalDateTime createdAt;

  protected TrustedDevice() {
    // JPA
  }

  public TrustedDevice(
      String memberId,
      String kind,
      String name,
      String secretHash,
      String pinHash,
      LocalDateTime expiresAt) {
    this.id = UUID.randomUUID();
    this.memberId = memberId;
    this.kind = kind;
    this.name = name;
    this.secretHash = secretHash;
    this.pinHash = pinHash;
    this.expiresAt = expiresAt;
    this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
    this.lastUsedAt = createdAt;
  }

  public boolean isActive() {
    return !revoked && (expiresAt == null || expiresAt.isAfter(LocalDateTime.now(ZoneOffset.UTC)));
  }

  public boolean isPhone() {
    return PHONE.equals(kind);
  }

  public UUID getId() {
    return id;
  }

  public String getMemberId() {
    return memberId;
  }

  public String getName() {
    return name;
  }

  public String getSecretHash() {
    return secretHash;
  }

  public String getPinHash() {
    return pinHash;
  }

  public String getBiometricHash() {
    return biometricHash;
  }

  public LocalDateTime getLastUsedAt() {
    return lastUsedAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }
}
