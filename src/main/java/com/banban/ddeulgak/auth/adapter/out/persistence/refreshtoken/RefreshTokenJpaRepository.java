package com.banban.ddeulgak.auth.adapter.out.persistence.refreshtoken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, UUID> {

  Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

  @Modifying
  @Query(
      """
      update RefreshTokenJpaEntity t set t.revokedAt = :now
      where t.tokenHash = :tokenHash and t.revokedAt is null
      """)
  int revoke(String tokenHash, Instant now);

  @Modifying
  @Query(
      """
      update RefreshTokenJpaEntity t set t.revokedAt = :now
      where t.userId = :userId and t.revokedAt is null
      """)
  int revokeAllByUserId(UUID userId, Instant now);
}
