package com.banban.ddeulgak.bookmark.application.port.in;

import java.util.List;
import java.util.UUID;

public interface GetBookmarksUseCase {

  List<BookmarkResult> list(UUID userId);
}
