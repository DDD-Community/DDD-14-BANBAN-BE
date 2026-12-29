package com.banban.ddeulgak.notification.adapter.out.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "fcm.enabled", havingValue = "true")
class FcmConfig {

  @Bean
  FirebaseMessaging firebaseMessaging(@Value("${fcm.credentials-path}") String credentialsPath)
      throws IOException {
    try (InputStream credentials = Files.newInputStream(Path.of(credentialsPath))) {
      FirebaseOptions options =
          FirebaseOptions.builder()
              .setCredentials(GoogleCredentials.fromStream(credentials))
              .build();
      return FirebaseMessaging.getInstance(FirebaseApp.initializeApp(options));
    }
  }
}
