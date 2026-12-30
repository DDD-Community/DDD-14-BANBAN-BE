package com.banban.ddeulgak.notification.adapter.out.persistence.devicetoken;

import com.banban.ddeulgak.notification.application.domain.DevicePlatform;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "device_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class DeviceTokenJpaEntity {

  @Id private UUID id;

  private UUID userId;

  private String token;

  @Enumerated(EnumType.STRING)
  private DevicePlatform platform;

  private Instant createdAt;

  private Instant updatedAt;
}
