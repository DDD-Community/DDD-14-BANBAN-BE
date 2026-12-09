package com.banban.ddeulgak.bookmark.application.port.in;

import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import java.time.LocalDate;

public record BookmarkedIdea(int categoryId, String categoryName, LocalDate date, Card card) {}
