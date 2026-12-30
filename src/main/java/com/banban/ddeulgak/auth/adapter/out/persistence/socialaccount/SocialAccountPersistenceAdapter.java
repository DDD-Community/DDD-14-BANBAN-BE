package com.banban.ddeulgak.auth.adapter.out.persistence.socialaccount;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import com.banban.ddeulgak.auth.application.port.in.AuthErrorCode;
import com.banban.ddeulgak.auth.application.port.out.SocialAccountRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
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
    try {
      return toDomain(
          socialAccountJpaRepository.saveAndFlush(
              new SocialAccountJpaEntity(
                  socialAccount.userId(),
                  socialAccount.provider(),
                  socialAccount.providerUserId())));
    } catch (DataIntegrityViolationException e) {
      throw new BusinessException(
          AuthErrorCode.ALREADY_REGISTERED,
          "A user is already registered with this " + socialAccount.provider() + " account",
          e);
    }
  }

  @Override
  public Optional<SocialAccount> findByUserId(UUID userId) {
    return socialAccountJpaRepository.findByUserId(userId).map(this::toDomain);
  }

  @Override
  public void deleteByUserId(UUID userId) {
    socialAccountJpaRepository.deleteByUserId(userId);
  }

  private SocialAccount toDomain(SocialAccountJpaEntity entity) {
    return new SocialAccount(entity.getUserId(), entity.getProvider(), entity.getProviderUserId());
  }
}
