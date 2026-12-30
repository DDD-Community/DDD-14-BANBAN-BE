package com.banban.ddeulgak.auth.application.port.out;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import java.util.Optional;
import java.util.UUID;

public interface SocialAccountRepository {

  Optional<SocialAccount> findByProviderAndProviderUserId(
      SocialProvider provider, String providerUserId);

  Optional<SocialAccount> findByUserId(UUID userId);

  SocialAccount save(SocialAccount socialAccount);

  void deleteByUserId(UUID userId);
}
