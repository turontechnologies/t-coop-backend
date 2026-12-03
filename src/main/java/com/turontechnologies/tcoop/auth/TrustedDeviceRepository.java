package com.turontechnologies.tcoop.auth;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/**
 * Changes are single statements on purpose: saving a whole loaded row could undo a removal or a
 * wrong-PIN count that happened at the same moment.
 */
public interface TrustedDeviceRepository extends JpaRepository<TrustedDevice, UUID> {

  List<TrustedDevice> findAllByMemberIdAndKindAndRevokedFalse(String memberId, String kind);

  /** Uses up one PIN try; 0 means the phone is locked or removed. */
  @Modifying
  @Transactional
  @Query(
      "update TrustedDevice d set d.pinAttempts = d.pinAttempts + 1"
          + " where d.id = ?1 and d.revoked = false and d.pinAttempts < ?2")
  int takePinAttempt(UUID id, int max);

  @Query("select d.pinAttempts from TrustedDevice d where d.id = ?1")
  int pinAttempts(UUID id);

  @Modifying
  @Transactional
  @Query(
      "update TrustedDevice d set d.pinAttempts = 0, d.lastUsedAt = ?2"
          + " where d.id = ?1 and d.revoked = false")
  int markUsed(UUID id, LocalDateTime now);

  @Modifying
  @Transactional
  @Query("update TrustedDevice d set d.pinHash = ?2 where d.id = ?1 and d.revoked = false")
  int changePin(UUID id, String pinHash);

  @Modifying
  @Transactional
  @Query("update TrustedDevice d set d.biometricHash = ?2 where d.id = ?1 and d.revoked = false")
  int changeBiometric(UUID id, String biometricHash);

  @Modifying
  @Transactional
  @Query(
      "update TrustedDevice d set d.revoked = true"
          + " where d.memberId = ?1 and d.kind = ?2 and d.revoked = false")
  int revokeAll(String memberId, String kind);
}
