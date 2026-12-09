package com.banban.ddeulgak.bookmark.application.port.in;

import java.util.List;
import java.util.UUID;

public record DeleteBookmarksCommand(UUID userId, List<UUID> ids) {

  public DeleteBookmarksCommand {
    if (ids == null || ids.isEmpty()) {
      throw new IllegalArgumentException("ids must not be empty");
    }
  }
}
