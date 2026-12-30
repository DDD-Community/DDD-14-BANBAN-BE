package com.banban.ddeulgak.bookmark.application.port.out;

import com.banban.ddeulgak.bookmark.application.domain.Bookmark;
import java.util.List;
import java.util.UUID;

public interface BookmarkRepository {

  Bookmark save(Bookmark bookmark);

  List<Bookmark> findAllByUserIdLatestFirst(UUID userId);

  void deleteAllByUserIdAndIds(UUID userId, List<UUID> ids);

  void deleteAllByUserId(UUID userId);
}
