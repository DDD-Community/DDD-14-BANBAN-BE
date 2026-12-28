CREATE TABLE card_comments (
    id uuid PRIMARY KEY,
    category_id integer NOT NULL,
    run_date date NOT NULL,
    rank integer NOT NULL,
    idea_type text NOT NULL,
    author_id uuid NOT NULL REFERENCES users (id),
    parent_id uuid REFERENCES card_comments (id),
    body varchar(1000) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted_at timestamptz
);

CREATE INDEX card_comments_card_idx
    ON card_comments (category_id, run_date, rank, idea_type, created_at, id);
CREATE INDEX card_comments_parent_idx ON card_comments (parent_id);

CREATE TABLE card_comment_hearts (
    comment_id uuid NOT NULL REFERENCES card_comments (id),
    user_id uuid NOT NULL REFERENCES users (id),
    PRIMARY KEY (comment_id, user_id)
);

CREATE TABLE card_comment_reports (
    comment_id uuid NOT NULL REFERENCES card_comments (id),
    reporter_id uuid NOT NULL REFERENCES users (id),
    reason varchar(500) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (comment_id, reporter_id)
);

CREATE TABLE user_blocks (
    blocker_id uuid NOT NULL REFERENCES users (id),
    blocked_id uuid NOT NULL REFERENCES users (id),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (blocker_id, blocked_id),
    CHECK (blocker_id <> blocked_id)
);
