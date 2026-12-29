package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import java.util.List;

public interface ArticleSource {
  List<Feed> feeds();

  List<Link> links(Feed feed);

  Article read(Link link);

  String body(Article article);

  record Feed(String press, String url) {}

  record Link(String press, String url, String author) {}
}
