CREATE INDEX card_comments_active_author_idx
    ON card_comments (author_id, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;
