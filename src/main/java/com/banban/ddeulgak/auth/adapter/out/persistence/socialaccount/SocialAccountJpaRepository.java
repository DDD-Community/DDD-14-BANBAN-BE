package com.banban.ddeulgak.auth.adapter.out.persistence.socialaccount;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface SocialAccountJpaRepository extends JpaRepository<SocialAccountJpaEntity, UUID> {

  Optional<SocialAccountJpaEntity> findByProviderAndProviderUserId(
      SocialProvider provider, String providerUserId);

  Optional<SocialAccountJpaEntity> findByUserId(UUID userId);

  void deleteByUserId(UUID userId);
}
