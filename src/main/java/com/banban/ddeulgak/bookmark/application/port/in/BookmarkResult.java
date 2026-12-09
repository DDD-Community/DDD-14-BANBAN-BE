package com.banban.ddeulgak.bookmark.application.port.in;

import java.time.Instant;
import java.util.UUID;

public record BookmarkResult(UUID id, Instant savedAt, BookmarkedIdea idea) {}
