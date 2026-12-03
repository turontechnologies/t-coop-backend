package com.turontechnologies.tcoop.auth;

import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface LoginChallengeRepository extends JpaRepository<LoginChallenge, UUID> {

  long countByMemberIdAndCreatedAtAfter(String memberId, LocalDateTime since);

  /** Uses up one try in a single statement, so tries sent at the same moment can't beat the limit. */
  @Modifying
  @Transactional
  @Query(
      "update LoginChallenge c set c.attempts = c.attempts + 1"
          + " where c.id = ?1 and c.used = false and c.attempts < ?2 and c.expiresAt > ?3")
  int takeAttempt(UUID id, int max, LocalDateTime now);

  /** 1 for the first caller only: a code works once. */
  @Modifying
  @Transactional
  @Query("update LoginChallenge c set c.used = true where c.id = ?1 and c.used = false")
  int markUsed(UUID id);

  /** A new code replaces any earlier one. */
  @Modifying
  @Transactional
  @Query("update LoginChallenge c set c.used = true where c.memberId = ?1 and c.used = false")
  int cancelAll(String memberId);
}
