package com.banban.ddeulgak.trendidea.adapter.out;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

enum Press {
  CONSUMER_TIMES(
      "컨슈머타임스", "#article-view-content-div", List.of("https://www.cstimes.com/rss/allArticle.xml")),
  TEN_ASIA(
      "텐아시아",
      "#article-body",
      feeds("https://www.tenasia.co.kr/rss/%s/", "tv-drama", "topic", "music", "movie")),
  SPORTS_CHOSUN(
      "스포츠조선",
      "article.article-Box",
      feeds(
          "https://www.sportschosun.com/rss/index_%s.htm",
          "all", "enter", "bs", "sc", "bb", "vb", "gf", "life", "other")),
  CHOSUN_BIZ(
      "조선비즈",
      null,
      feeds(
          "https://biz.chosun.com/arc/outboundfeeds/rss/category/%s/?outputType=xml",
          "stock",
          "industry",
          "distribution",
          "it-science",
          "policy",
          "real_estate",
          "international",
          "culture",
          "opinion",
          "topics",
          "science-chosun"));

  private final String label;
  private final String bodySelector;
  private final List<String> feedUrls;

  Press(String label, String bodySelector, List<String> feedUrls) {
    this.label = label;
    this.bodySelector = bodySelector;
    this.feedUrls = feedUrls;
  }

  String label() {
    return label;
  }

  String bodySelector() {
    return bodySelector;
  }

  List<String> feedUrls() {
    return feedUrls;
  }

  static Press of(String label) {
    return Arrays.stream(values())
        .filter(press -> press.label.equals(label))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unknown press " + label));
  }

  private static List<String> feeds(String template, String... sections) {
    return Stream.of(sections).map(template::formatted).toList();
  }
}
