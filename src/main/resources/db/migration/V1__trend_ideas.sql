CREATE TABLE trend_idea_batch (
    run_date date PRIMARY KEY
);

CREATE TABLE trend_idea_snapshot (
    category_id integer NOT NULL CHECK (category_id > 0),
    run_date date NOT NULL REFERENCES trend_idea_batch (run_date),
    payload jsonb NOT NULL,
    PRIMARY KEY (category_id, run_date)
);
