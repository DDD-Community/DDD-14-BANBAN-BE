package com.banban.ddeulgak.bookmark.adapter.out.persistence.bookmark;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "bookmarks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class BookmarkJpaEntity {

  @Id
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  private UUID userId;

  private int categoryId;

  private LocalDate runDate;

  @Column(name = "rank")
  private int rank;

  private String ideaType;

  @JdbcTypeCode(SqlTypes.JSON)
  private String content;

  @CreationTimestamp private Instant createdAt;

  BookmarkJpaEntity(
      UUID userId, int categoryId, LocalDate runDate, int rank, String ideaType, String content) {
    this.userId = userId;
    this.categoryId = categoryId;
    this.runDate = runDate;
    this.rank = rank;
    this.ideaType = ideaType;
    this.content = content;
  }
}
