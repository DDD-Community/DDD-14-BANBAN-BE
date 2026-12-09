create table bookmarks (
    id          uuid        primary key,
    user_id     uuid        not null references users (id),
    category_id integer     not null,
    run_date    date        not null,
    rank        integer     not null,
    content     jsonb       not null,
    created_at  timestamptz not null,
    unique (user_id, category_id, run_date, rank)
);
