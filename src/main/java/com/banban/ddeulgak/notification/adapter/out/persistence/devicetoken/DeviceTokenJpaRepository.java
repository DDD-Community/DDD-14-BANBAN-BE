package com.banban.ddeulgak.notification.adapter.out.persistence.devicetoken;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

interface DeviceTokenJpaRepository extends JpaRepository<DeviceTokenJpaEntity, UUID> {

  @Modifying
  @Query(
      value =
          """
          insert into device_tokens (id, user_id, token, platform, created_at, updated_at)
          values (gen_random_uuid(), :userId, :token, :platform, now(), now())
          on conflict (token) do update
              set user_id = excluded.user_id,
                  platform = excluded.platform,
                  updated_at = excluded.updated_at
          """,
      nativeQuery = true)
  void upsert(UUID userId, String token, String platform);

  @Modifying
  @Query("delete from DeviceTokenJpaEntity d where d.userId = :userId and d.token = :token")
  void deleteByUserIdAndToken(UUID userId, String token);

  @Query("select d.token from DeviceTokenJpaEntity d where d.userId = :userId")
  List<String> findTokensByUserId(UUID userId);

  @Modifying
  @Transactional
  @Query("delete from DeviceTokenJpaEntity d where d.token in :tokens")
  void deleteByTokens(List<String> tokens);

  @Modifying
  @Query("delete from DeviceTokenJpaEntity d where d.userId = :userId")
  void deleteByUserId(UUID userId);
}
