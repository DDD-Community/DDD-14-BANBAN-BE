package com.banban.ddeulgak.auth.application.port.out;

import com.banban.ddeulgak.auth.application.domain.SocialAccount;
import com.banban.ddeulgak.auth.application.domain.SocialProvider;
import java.util.Optional;

public interface SocialAccountRepository {

  Optional<SocialAccount> findByProviderAndProviderUserId(
      SocialProvider provider, String providerUserId);

  SocialAccount save(SocialAccount socialAccount);
}
