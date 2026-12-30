package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface UserPreferenceJpaRepository extends JpaRepository<UserPreferenceJpaEntity, UUID> {

  @Query(
      """
      select p.userId from UserPreferenceJpaEntity p
      where p.pushEnabled = true and p.notificationTime = :notificationTime
      """)
  List<UUID> findPushEnabledUserIdsByNotificationTime(LocalTime notificationTime);
}
