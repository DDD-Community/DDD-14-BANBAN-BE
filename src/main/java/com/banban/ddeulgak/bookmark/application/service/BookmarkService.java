package com.banban.ddeulgak.bookmark.application.service;

import com.banban.ddeulgak.bookmark.application.domain.Bookmark;
import com.banban.ddeulgak.bookmark.application.port.in.BookmarkErrorCode;
import com.banban.ddeulgak.bookmark.application.port.in.BookmarkResult;
import com.banban.ddeulgak.bookmark.application.port.in.BookmarkedIdea;
import com.banban.ddeulgak.bookmark.application.port.in.DeleteBookmarksCommand;
import com.banban.ddeulgak.bookmark.application.port.in.DeleteBookmarksUseCase;
import com.banban.ddeulgak.bookmark.application.port.in.GetBookmarksUseCase;
import com.banban.ddeulgak.bookmark.application.port.in.SaveBookmarkCommand;
import com.banban.ddeulgak.bookmark.application.port.in.SaveBookmarkUseCase;
import com.banban.ddeulgak.bookmark.application.port.out.BookmarkRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Card;
import com.banban.ddeulgak.trendidea.application.port.in.TrendIdeas.Response;
import com.banban.ddeulgak.user.application.port.in.UserWithdrawn;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
class BookmarkService implements SaveBookmarkUseCase, GetBookmarksUseCase, DeleteBookmarksUseCase {

  private final TrendIdeas trendIdeas;
  private final BookmarkRepository bookmarkRepository;
  private final JsonMapper jsonMapper;

  @Override
  @Transactional
  public UUID save(SaveBookmarkCommand command) {
    Response snapshot =
        trendIdeas
            .find(command.categoryId(), command.date())
            .orElseThrow(() -> ideaNotFound(command));
    Card card =
        snapshot.cards().stream()
            .filter(candidate -> candidate.rank() == command.rank())
            .findFirst()
            .orElseThrow(() -> ideaNotFound(command));
    BookmarkedIdea idea =
        new BookmarkedIdea(snapshot.categoryId(), snapshot.categoryName(), snapshot.date(), card);
    return bookmarkRepository
        .save(
            Bookmark.create(
                command.userId(),
                command.categoryId(),
                command.date(),
                command.rank(),
                snapshot.ideaType() == null ? "LEGACY" : snapshot.ideaType(),
                jsonMapper.writeValueAsString(idea)))
        .id();
  }

  @Override
  @Transactional(readOnly = true)
  public List<BookmarkResult> list(UUID userId) {
    return bookmarkRepository.findAllByUserIdLatestFirst(userId).stream()
        .map(bookmark ->
            new BookmarkResult(
                bookmark.id(),
                bookmark.savedAt(),
                jsonMapper.readValue(bookmark.content(), BookmarkedIdea.class)))
        .toList();
  }

  @Override
  @Transactional
  public void delete(DeleteBookmarksCommand command) {
    bookmarkRepository.deleteAllByUserIdAndIds(command.userId(), command.ids());
  }

  private static BusinessException ideaNotFound(SaveBookmarkCommand command) {
    return new BusinessException(
        BookmarkErrorCode.IDEA_NOT_FOUND,
        "Idea not found: category "
            + command.categoryId()
            + ", date "
            + command.date()
            + ", rank "
            + command.rank());
  }

  @EventListener
  public void on(UserWithdrawn event) {
    bookmarkRepository.deleteAllByUserId(event.userId());
  }
}
