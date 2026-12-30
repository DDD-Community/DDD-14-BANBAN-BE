package com.banban.ddeulgak.trendidea;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.banban.ddeulgak.IntegrationTest;
import com.banban.ddeulgak.trendidea.application.port.in.PrepareIdeas;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@TestPropertySource(
    properties = {
      "idea-pipeline.enabled=true",
      "idea-pipeline.article-cron=-",
      "idea-pipeline.idea-cron=-",
      "idea-pipeline.trigger-key=test-key"
    })
class IdeaTriggerIntegrationTest {
  private static final String TRIGGER = "/internal/ideas";

  @Autowired MockMvc mvc;
  @MockitoBean PrepareIdeas ideas;

  @Test
  void rejectsMissingOrWrongKey() throws Exception {
    mvc.perform(post(TRIGGER)).andExpect(status().isUnauthorized());
    mvc.perform(post(TRIGGER).header("X-API-Key", "wrong")).andExpect(status().isUnauthorized());

    verifyNoInteractions(ideas);
  }

  @Test
  void startsPreparationAndRejectsOverlappingRequest() throws Exception {
    var finish = new CountDownLatch(1);
    doAnswer(
            call -> {
              finish.await();
              return null;
            })
        .when(ideas)
        .prepare(any(), anyInt());
    try {
      mvc.perform(post(TRIGGER).header("X-API-Key", "test-key")).andExpect(status().isAccepted());
      mvc.perform(post(TRIGGER).header("X-API-Key", "test-key")).andExpect(status().isConflict());
    } finally {
      finish.countDown();
    }

    verify(ideas, timeout(5000)).prepare(any(), anyInt());
  }

  @Test
  void isHiddenFromApiDocs() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paths['" + TRIGGER + "']").doesNotExist());
  }
}
