package com.banban.ddeulgak.trendidea.application.domain;

import java.util.List;

public record IdeaCandidate(IdeaDraft draft, List<Article> articles) {}
