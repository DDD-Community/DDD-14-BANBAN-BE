package com.banban.ddeulgak.bookmark.application.port.in;

import java.time.LocalDate;
import java.util.UUID;

public record SaveBookmarkCommand(UUID userId, int categoryId, LocalDate date, int rank) {}
