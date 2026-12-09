package com.banban.ddeulgak.bookmark.application.port.in;

import java.util.UUID;

public interface SaveBookmarkUseCase {

  UUID save(SaveBookmarkCommand command);
}
