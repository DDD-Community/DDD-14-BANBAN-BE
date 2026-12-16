ALTER TABLE trend_idea_snapshot
    ADD COLUMN idea_type text NOT NULL DEFAULT 'LEGACY',
    DROP CONSTRAINT trend_idea_snapshot_pkey,
    ADD PRIMARY KEY (category_id, idea_type, run_date);

ALTER TABLE bookmarks
    ADD COLUMN idea_type text NOT NULL DEFAULT 'LEGACY',
    DROP CONSTRAINT bookmarks_user_id_category_id_run_date_rank_key,
    ADD UNIQUE (user_id, category_id, run_date, rank, idea_type);
