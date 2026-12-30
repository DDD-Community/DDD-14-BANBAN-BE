create table notifications (
    id          uuid          primary key,
    user_id     uuid          not null references users (id),
    type        varchar(20)   not null,
    body        varchar(1000) not null,
    idea_date   date          not null,
    category_id integer,
    rank        integer,
    comment_id  uuid,
    read_at     timestamptz,
    created_at  timestamptz   not null
);

create unique index notifications_daily_idea_idx
    on notifications (user_id, idea_date) where type = 'DAILY_IDEA';

create index notifications_user_id_created_at_idx on notifications (user_id, created_at desc);
