package com.banban.ddeulgak.bookmark.adapter.in.web;

import com.banban.ddeulgak.bookmark.application.port.in.DeleteBookmarksCommand;
import com.banban.ddeulgak.bookmark.application.port.in.DeleteBookmarksUseCase;
import com.banban.ddeulgak.bookmark.application.port.in.GetBookmarksUseCase;
import com.banban.ddeulgak.bookmark.application.port.in.SaveBookmarkUseCase;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookmarks")
@RequiredArgsConstructor
class BookmarkController implements BookmarkApi {

  private final SaveBookmarkUseCase saveBookmarkUseCase;
  private final GetBookmarksUseCase getBookmarksUseCase;
  private final DeleteBookmarksUseCase deleteBookmarksUseCase;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Override
  public SaveBookmarkResponse save(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SaveBookmarkRequest request) {
    return new SaveBookmarkResponse(saveBookmarkUseCase.save(request.toCommand(userId(jwt))));
  }

  @GetMapping
  @Override
  public BookmarksResponse list(@AuthenticationPrincipal Jwt jwt) {
    return BookmarksResponse.from(getBookmarksUseCase.list(userId(jwt)));
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Override
  public void delete(@AuthenticationPrincipal Jwt jwt, @RequestParam List<UUID> ids) {
    deleteBookmarksUseCase.delete(new DeleteBookmarksCommand(userId(jwt), ids));
  }

  private static UUID userId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }
}
