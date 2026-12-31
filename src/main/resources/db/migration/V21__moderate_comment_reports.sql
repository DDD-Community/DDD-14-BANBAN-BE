ALTER TABLE card_comments
    ADD COLUMN hidden_at timestamptz,
    ADD COLUMN report_round integer NOT NULL DEFAULT 0;

ALTER TABLE card_comment_reports
    ADD COLUMN report_round integer NOT NULL DEFAULT 0,
    DROP CONSTRAINT card_comment_reports_pkey,
    ADD PRIMARY KEY (comment_id, report_round, reporter_id);

UPDATE card_comments c
SET hidden_at = CURRENT_TIMESTAMP
WHERE c.deleted_at IS NULL AND c.id IN (
    SELECT comment_id
    FROM card_comment_reports
    GROUP BY comment_id
    HAVING count(*) >= 3
);
