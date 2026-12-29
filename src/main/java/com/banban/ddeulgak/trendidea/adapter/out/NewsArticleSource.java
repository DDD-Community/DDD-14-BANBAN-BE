package com.banban.ddeulgak.trendidea.adapter.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.port.out.ArticleSource;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class NewsArticleSource implements ArticleSource {
  private static final String NON_BODY =
      "script, style, figure, figcaption, .view-copyright, .view-editors, #article-sns,"
          + " .advertisement-area, .ad-area-wrap, .ad-template, [class^=article-copy],"
          + " .article-foot, .article-bottom, .sns, .reporter, .copyright";
  private static final String TITLE_SUFFIX = " \\| 텐아시아$";
  private static final String CHOSUN_BIZ_CONTENT = "Fusion.globalContent=";

  private final HttpPageLoader pages;
  private final JsonMapper json;

  NewsArticleSource(HttpPageLoader pages, JsonMapper json) {
    this.pages = pages;
    this.json = json;
  }

  @Override
  public List<Feed> feeds() {
    return Arrays.stream(Press.values())
        .flatMap(press -> press.feedUrls().stream().map(url -> new Feed(press.label(), url)))
        .toList();
  }

  @Override
  public List<Link> links(Feed feed) {
    var items = Jsoup.parse(pages.load(feed.url()), "", Parser.xmlParser()).select("item");
    if (items.isEmpty()) {
      throw new IllegalStateException("Feed has no items");
    }
    return items.stream()
        .map(item ->
            new Link(
                feed.press(),
                item.select("> link").text().strip(),
                item.select("> author, > dc|creator").text()))
        .filter(link -> link.url().startsWith("https://"))
        .distinct()
        .toList();
  }

  @Override
  public Article read(Link link) {
    Press press = Press.of(link.press());
    Document page = Jsoup.parse(pages.load(link.url()), link.url());
    String body = body(press, page);
    String lead = press == Press.CHOSUN_BIZ ? body : meta(page, "og:description");
    return Article.of(
        link.url(),
        link.press(),
        meta(page, "og:title").replaceFirst(TITLE_SUFFIX, ""),
        lead,
        OffsetDateTime.parse(meta(page, "article:published_time")).toInstant(),
        link.author(),
        body);
  }

  @Override
  public String body(Article article) {
    Document page = Jsoup.parse(pages.load(article.url()), article.url());
    return body(Press.of(article.press()), page);
  }

  private String body(Press press, Document page) {
    if (press == Press.CHOSUN_BIZ) {
      return chosunBizBody(page);
    }
    Element body = page.selectFirst(press.bodySelector());
    if (body == null) {
      throw new IllegalStateException("Article body is missing");
    }
    body.select(NON_BODY).remove();
    return body.text();
  }

  private String chosunBizBody(Document page) {
    String script =
        page.select("script").stream()
            .map(Element::data)
            .filter(data -> data.contains(CHOSUN_BIZ_CONTENT))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Article body is missing"));
    int start = script.indexOf(CHOSUN_BIZ_CONTENT) + CHOSUN_BIZ_CONTENT.length();
    JsonNode content =
        json.reader()
            .without(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .readTree(script.substring(start));
    return content
        .path("content_elements")
        .valueStream()
        .filter(element -> "text".equals(element.path("type").asString("")))
        .map(element -> Jsoup.parse(element.path("content").asString("")).text())
        .collect(Collectors.joining(" "));
  }

  private String meta(Document page, String property) {
    Element meta = page.selectFirst("meta[property=" + property + "]");
    if (meta == null || meta.attr("content").isBlank()) {
      throw new IllegalStateException(property + " is missing");
    }
    return Parser.unescapeEntities(meta.attr("content"), true).replaceAll("\\s+", " ").strip();
  }
}
