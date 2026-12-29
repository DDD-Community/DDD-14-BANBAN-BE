package com.banban.ddeulgak.trendidea.application.domain;

import java.time.Instant;
import java.util.regex.Pattern;

public record Article(
    String url, String press, String title, String lead, Instant publishedAt, Exclusion exclusion) {
  private static final int LEAD_LENGTH = 300;
  private static final int MIN_BODY_LENGTH = 150;
  private static final String WIRE_NAMES = "(?:연합뉴스|뉴스1|뉴시스)";
  private static final Pattern WIRE_AUTHOR = Pattern.compile(WIRE_NAMES);
  private static final Pattern WIRE_BODY =
      Pattern.compile(
          "저작권자[^가-힣]{0,8}"
              + WIRE_NAMES
              + "|[(\\[][^)\\]]{0,15}"
              + WIRE_NAMES
              + "[)\\]] ?[^.]{0,25}(?:기자|특파원)");
  private static final Pattern AFFILIATE_AUTHOR = Pattern.compile("OSEN|조선일보");
  private static final Pattern AI_USE = Pattern.compile("AI ?학습|인공지능 ?학습|AI ?활용 ?금지|AI ?이용 ?금지");
  private static final Pattern RIGHTS_NOTICE = Pattern.compile("저작권|무단");

  public enum Exclusion {
    WIRE,
    AFFILIATE,
    AI_USE_PROHIBITED,
    TOO_SHORT
  }

  public static Article of(
      String url,
      String press,
      String title,
      String lead,
      Instant publishedAt,
      String author,
      String body) {
    return new Article(url, press, title, shorten(lead), publishedAt, exclusion(author, body));
  }

  private static String shorten(String lead) {
    return lead.length() <= LEAD_LENGTH ? lead : lead.substring(0, LEAD_LENGTH);
  }

  private static Exclusion exclusion(String author, String body) {
    if (AFFILIATE_AUTHOR.matcher(author).find()) {
      return Exclusion.AFFILIATE;
    }
    if (WIRE_AUTHOR.matcher(author).find() || WIRE_BODY.matcher(body).find()) {
      return Exclusion.WIRE;
    }
    if (RIGHTS_NOTICE.matcher(body).find() && AI_USE.matcher(body).find()) {
      return Exclusion.AI_USE_PROHIBITED;
    }
    return body.length() < MIN_BODY_LENGTH ? Exclusion.TOO_SHORT : null;
  }
}
