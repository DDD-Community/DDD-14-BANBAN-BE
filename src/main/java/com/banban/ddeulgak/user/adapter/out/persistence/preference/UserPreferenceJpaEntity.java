package com.banban.ddeulgak.user.adapter.out.persistence.preference;

import com.banban.ddeulgak.user.application.domain.IdeaType;
import com.banban.ddeulgak.user.application.domain.InterestCategory;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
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

  @Enumerated(EnumType.STRING)
  private InterestCategory interestCategory;

  @Enumerated(EnumType.STRING)
  private IdeaType ideaType;

  private LocalTime notificationTime;

  private boolean pushEnabled;

  @UpdateTimestamp private Instant updatedAt;
}
