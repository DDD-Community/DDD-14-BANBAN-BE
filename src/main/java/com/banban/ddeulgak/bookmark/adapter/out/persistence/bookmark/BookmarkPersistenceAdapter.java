package com.banban.ddeulgak.bookmark.adapter.out.persistence.bookmark;

import com.banban.ddeulgak.bookmark.application.domain.Bookmark;
import com.banban.ddeulgak.bookmark.application.port.in.BookmarkErrorCode;
import com.banban.ddeulgak.bookmark.application.port.out.BookmarkRepository;
import com.banban.ddeulgak.common.domain.exception.BusinessException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class BookmarkPersistenceAdapter implements BookmarkRepository {

  private final BookmarkJpaRepository bookmarkJpaRepository;

  @Override
  public Bookmark save(Bookmark bookmark) {
    try {
      return toDomain(
          bookmarkJpaRepository.saveAndFlush(
              new BookmarkJpaEntity(
                  bookmark.userId(),
                  bookmark.categoryId(),
                  bookmark.runDate(),
                  bookmark.rank(),
                  bookmark.ideaType(),
                  bookmark.content())));
    } catch (DataIntegrityViolationException e) {
      throw new BusinessException(
          BookmarkErrorCode.ALREADY_BOOKMARKED, "Idea is already bookmarked", e);
    }
  }

  @Override
  public List<Bookmark> findAllByUserIdLatestFirst(UUID userId) {
    return bookmarkJpaRepository.findAllByUserIdOrderByCreatedAtDescIdDesc(userId).stream()
        .map(this::toDomain)
        .toList();
  }

  @Override
  public void deleteAllByUserIdAndIds(UUID userId, List<UUID> ids) {
    bookmarkJpaRepository.deleteAllByUserIdAndIds(userId, ids);
  }

  @Override
  public void deleteAllByUserId(UUID userId) {
    bookmarkJpaRepository.deleteAllByUserId(userId);
  }

  private Bookmark toDomain(BookmarkJpaEntity entity) {
    return new Bookmark(
        entity.getId(),
        entity.getUserId(),
        entity.getCategoryId(),
        entity.getRunDate(),
        entity.getRank(),
        entity.getIdeaType(),
        entity.getContent(),
        entity.getCreatedAt());
  }
}
