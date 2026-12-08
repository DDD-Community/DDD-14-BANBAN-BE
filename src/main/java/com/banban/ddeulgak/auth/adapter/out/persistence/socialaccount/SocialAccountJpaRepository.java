package com.banban.ddeulgak.auth.adapter.out.persistence.socialaccount;

import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface SocialAccountJpaRepository extends JpaRepository<SocialAccountJpaEntity, Long> {

  Optional<SocialAccountJpaEntity> findByProviderAndProviderUserId(
      SocialProvider provider, String providerUserId);
}
