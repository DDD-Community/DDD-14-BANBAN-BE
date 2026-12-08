package com.banban.ddeulgak.auth.adapter.out.persistence.socialaccount;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SocialAccountPersistenceAdapter implements SocialAccountRepository {

  private final SocialAccountJpaRepository socialAccountJpaRepository;

  @Override
  public Optional<SocialAccount> findByProviderAndProviderUserId(
      SocialProvider provider, String providerUserId) {
    return socialAccountJpaRepository
        .findByProviderAndProviderUserId(provider, providerUserId)
        .map(this::toDomain);
  }

  @Override
  public SocialAccount save(SocialAccount socialAccount) {
    return toDomain(
        socialAccountJpaRepository.save(
            new SocialAccountJpaEntity(
                socialAccount.userId(), socialAccount.provider(), socialAccount.providerUserId())));
  }

  private SocialAccount toDomain(SocialAccountJpaEntity entity) {
    return new SocialAccount(entity.getUserId(), entity.getProvider(), entity.getProviderUserId());
  }
}
