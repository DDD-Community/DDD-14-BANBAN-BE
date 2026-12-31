package com.banban.ddeulgak.comment.application.port.in;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface CardDiscussion {
  List<AuthoredComment> listMine(UUID viewer);

  List<Comment> list(UUID viewer, int categoryId, LocalDate date, int rank);

  Comment post(UUID viewer, int categoryId, LocalDate date, int rank, UUID parentId, String body);

  Comment edit(UUID viewer, UUID id, String body);

  void delete(UUID viewer, UUID id);

  int deleteMine(UUID viewer, List<UUID> ids);

  void heart(UUID viewer, UUID id);

  void removeHeart(UUID viewer, UUID id);

  void report(UUID viewer, UUID id, String reason);

  List<BlockedUser> blocks(UUID viewer);

  void block(UUID viewer, UUID target);

  void unblock(UUID viewer, UUID target);

  record Comment(
      UUID id,
      UUID parentId,
      UUID authorId,
      String nickname,
      String body,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt,
      boolean deleted,
      long heartCount,
      boolean hearted,
      String status) {}

  record AuthoredComment(
      UUID id,
      UUID parentId,
      UUID authorId,
      String nickname,
      String body,
      OffsetDateTime createdAt,
      OffsetDateTime updatedAt,
      long heartCount,
      boolean hearted,
      int categoryId,
      LocalDate date,
      int rank,
      String ideaType,
      String status) {}

  record BlockedUser(UUID userId, String nickname) {}
}
