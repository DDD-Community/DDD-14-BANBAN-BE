package com.banban.ddeulgak.trendidea.application.service;

import com.banban.ddeulgak.trendidea.application.domain.TrendCategory;
import com.banban.ddeulgak.trendidea.application.domain.TrendEvidence.KeywordSource;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNews;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.CardNewsIdea;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Feature;
import com.banban.ddeulgak.trendidea.application.port.in.GenerateCardNews.Slide;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.IdeaType;
import com.banban.ddeulgak.trendidea.application.port.out.TrendIdeaAnalyzer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

final class HistoricalTrendCards {
  private HistoricalTrendCards() {}

  static List<Card> complete(
      int categoryId, IdeaType type, List<Card> previous, List<String> history) {
    List<Card> cards = new ArrayList<>();
    var keywords = new LinkedHashSet<>(history);
    for (Card card : previous) {
      keywords.add(card.keyword());
      if (card.cardNews() != null
          && card.cardNews().idea() != null
          && cards.size() < TrendIdeaAnalyzer.TOP_CARD_COUNT) {
        cards.add(
            new Card(
                cards.size() + 1,
                card.keyword(),
                card.searchVolume(),
                card.increasePercentage(),
                card.startedAt(),
                card.naverInterest(),
                card.background(),
                card.reactions(),
                card.painPoints(),
                card.idea(),
                card.targetCustomer(),
                card.coreFeatures(),
                card.sources(),
                card.cardNews(),
                KeywordSource.HISTORICAL.name()));
      }
    }
    if (keywords.isEmpty()) {
      return List.of();
    }

    List<String> names =
        switch (type) {
          case MEME_TREND -> List.of("짤 문구 만들기", "한 줄 챌린지", "취향 투표");
          case PRACTICAL_TOOL -> List.of("링크 보관함", "할 일 체크리스트", "비교 메모장");
          case MONETIZATION -> List.of("유료 템플릿", "맞춤 정리 주문", "링크 모음 구독");
        };
    List<String> availableKeywords = List.copyOf(keywords);
    String imageKey = TrendCategory.find(categoryId).orElseThrow().name();
    while (cards.size() < TrendIdeaAnalyzer.TOP_CARD_COUNT) {
      int index = cards.size();
      String keyword = availableKeywords.get(index % availableKeywords.size());
      String name = names.get(index);
      String pitch = "관심 주제로 " + name + "을 시작해요";
      String target = "관심 주제로 직접 만들어 볼 사람";
      String background = "과거 수집 키워드를 바탕으로 한 제안";
      String reactions = "확인된 반응 자료 없음";
      List<Feature> features =
          switch (type) {
            case MEME_TREND ->
                List.of(
                    new Feature("문구 입력", "내 문구 입력하기"),
                    new Feature("미리보기", "공유 화면 확인하기"),
                    new Feature("공유", "결과 링크 복사하기"));
            case PRACTICAL_TOOL ->
                List.of(
                    new Feature("항목 추가", "필요한 항목 추가하기"),
                    new Feature("분류", "항목에 태그 붙이기"),
                    new Feature("검색", "저장한 항목 찾기"));
            case MONETIZATION ->
                List.of(
                    new Feature("샘플", "무료 예시 공개하기"),
                    new Feature("유료 옵션", "가격과 제공 범위 정하기"),
                    new Feature("결제", "구매 링크 연결하기"));
          };
      var idea =
          new CardNewsIdea(
              keyword,
              imageKey,
              "전에 모아 둔 키워드",
              "관심 주제,",
              "직접 만들어볼까?",
              name,
              pitch,
              "과거 키워드를 다시 보면서",
              "새 활용법을 찾는 중",
              "작은 버전부터 시작",
              "반응 자료 없음",
              List.of(),
              "주말에 첫 버전",
              target,
              features,
              1,
              null,
              null,
              null,
              null);
      var news =
          new CardNews(
              keyword + " · " + name,
              List.of(new Slide("아이디어", pitch), new Slide("대상", target)),
              idea);
      cards.add(
          new Card(
              index + 1,
              keyword,
              null,
              null,
              null,
              List.of(),
              background,
              reactions,
              "흩어진 아이디어를 바로 시도하기 어려움",
              name,
              target,
              features.stream().map(Feature::name).toList(),
              List.of(),
              news,
              KeywordSource.HISTORICAL.name()));
    }
    return List.copyOf(cards);
  }
}
