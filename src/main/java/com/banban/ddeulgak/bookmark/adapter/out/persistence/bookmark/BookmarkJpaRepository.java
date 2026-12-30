package com.banban.ddeulgak.bookmark.adapter.out.persistence.bookmark;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface BookmarkJpaRepository extends JpaRepository<BookmarkJpaEntity, UUID> {

  List<BookmarkJpaEntity> findAllByUserIdOrderByCreatedAtDescIdDesc(UUID userId);

  @Modifying
  @Query("delete from BookmarkJpaEntity b where b.userId = :userId and b.id in :ids")
  int deleteAllByUserIdAndIds(UUID userId, List<UUID> ids);

  @Modifying
  @Query("delete from BookmarkJpaEntity b where b.userId = :userId")
  void deleteAllByUserId(UUID userId);
}
