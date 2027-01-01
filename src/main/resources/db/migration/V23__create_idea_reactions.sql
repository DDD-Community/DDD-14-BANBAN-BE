CREATE TABLE idea_reactions (
    category_id integer NOT NULL,
    run_date date NOT NULL,
    rank integer NOT NULL,
    idea_type text NOT NULL,
    type text NOT NULL,
    user_id uuid NOT NULL REFERENCES users (id),
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (category_id, run_date, rank, idea_type, type, user_id)
);
