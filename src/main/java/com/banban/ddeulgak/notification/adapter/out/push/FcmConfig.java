package com.banban.ddeulgak.notification.adapter.out.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "fcm.enabled", havingValue = "true")
class FcmConfig {

  @Bean
  FirebaseMessaging firebaseMessaging(@Value("${fcm.credentials-json}") String credentialsJson)
      throws IOException {
    FirebaseOptions options =
        FirebaseOptions.builder()
            .setCredentials(
                GoogleCredentials.fromStream(
                    new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8))))
            .build();
    return FirebaseMessaging.getInstance(FirebaseApp.initializeApp(options));
  }
}
