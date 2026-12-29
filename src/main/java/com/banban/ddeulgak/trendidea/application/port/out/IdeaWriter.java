package com.banban.ddeulgak.trendidea.application.port.out;

import com.banban.ddeulgak.trendidea.application.domain.Article;
import com.banban.ddeulgak.trendidea.application.domain.ArticleSignal;
import com.banban.ddeulgak.trendidea.application.domain.IdeaDraft;
import com.banban.ddeulgak.trendidea.application.domain.RecentIdeaCard;
import java.util.List;
import java.util.Optional;

public interface IdeaWriter {
  List<ArticleSignal> screen(List<Article> articles);

  List<List<ArticleSignal>> group(List<ArticleSignal> signals);

  Optional<IdeaDraft> write(List<Source> sources);

  IdeaDraft shorten(IdeaDraft draft);

  List<List<Integer>> findSimilar(List<RecentIdeaCard> cards);

  record Source(ArticleSignal signal, String body) {}
}
