CREATE TABLE articles (
    url text PRIMARY KEY,
    press text NOT NULL,
    title text NOT NULL,
    lead text NOT NULL,
    published_at timestamptz NOT NULL,
    exclusion text,
    collected_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX articles_published_at_idx ON articles (published_at) WHERE exclusion IS NULL;
