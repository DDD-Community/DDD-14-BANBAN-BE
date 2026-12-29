package com.banban.ddeulgak.trendidea.adapter.out;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Feed;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource.Link;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class NewsArticleSourceTest {
  private static final String URL = "https://example.com/article?id=1";

  @Test
  void readsLinksFromPlainAndCdataItems() {
    var source =
        source(
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss xmlns:dc="http://purl.org/dc/elements/1.1/"><channel>
              <link>https://example.com</link>
              <item><link>https://example.com/article?id=1</link>
                <author>김기자</author></item>
              <item><link><![CDATA[https://example.com/2]]></link>
                <dc:creator><![CDATA[OSEN]]></dc:creator></item>
            </channel></rss>
            """);

    assertThat(source.links(new Feed("텐아시아", "https://example.com/rss")))
        .containsExactly(
            new Link("텐아시아", URL, "김기자"), new Link("텐아시아", "https://example.com/2", "OSEN"));
  }

  @Test
  void rejectsFeedWithoutItems() {
    assertThatThrownBy(
            () -> source("<html></html>").links(new Feed("텐아시아", "https://example.com/rss")))
        .hasMessage("Feed has no items");
  }

  @Test
  void readsArticleFromPageMetadataAndBody() {
    var source =
        source(
            """
            <meta property="og:title" content="&amp;#039;제목&amp;#039; | 텐아시아">
            <meta property="og:description" content="기사   앞부분">
            <meta property="article:published_time" content="2026-12-29T14:33:00+09:00">
            <div id="article-body"><figcaption>사진 설명</figcaption><p>%s</p>
              <div class="article-copyright">무단 전재, AI 학습 금지</div></div>
            """
                .formatted("가".repeat(150)));

    var article = source.read(new Link("텐아시아", URL, "김기자"));

    assertThat(article.title()).isEqualTo("'제목'");
    assertThat(article.lead()).isEqualTo("기사 앞부분");
    assertThat(article.publishedAt()).isEqualTo(Instant.parse("2026-12-29T05:33:00Z"));
    assertThat(article.exclusion()).isNull();
  }

  @Test
  void usesTheBodyAsTheChosunBizLead() {
    var source =
        source(
            """
            <meta property="og:title" content="제목">
            <meta property="og:description" content="제목 반복">
            <meta property="article:published_time" content="2026-12-29T05:38:39.527Z">
            <script>window.Fusion={};Fusion.globalContent={"content_elements":[
              {"type":"text","content":"<b>첫</b> 문단"},{"type":"image","content":"사진"},
              {"type":"text","content":"둘째 문단"}]};Fusion.other={};</script>
            """);

    assertThat(source.read(new Link("조선비즈", URL, "김기자")).lead()).isEqualTo("첫 문단 둘째 문단");
  }

  private NewsArticleSource source(String page) {
    HttpPageLoader pages = mock();
    when(pages.load(any())).thenReturn(page);
    return new NewsArticleSource(pages, JsonMapper.builder().build());
  }
}
