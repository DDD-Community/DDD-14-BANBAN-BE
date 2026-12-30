package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "user_preferences")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class UserPreferenceJpaEntity {

  @Id private UUID userId;

  private LocalTime notificationTime;

  private boolean pushEnabled;

  private boolean replyPushEnabled;

  private LocalTime previousNotificationTime;

  private LocalDate notificationTimeChangedOn;

  @UpdateTimestamp private Instant updatedAt;
}
