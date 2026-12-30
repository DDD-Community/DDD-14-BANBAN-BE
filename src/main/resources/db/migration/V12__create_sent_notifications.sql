create table sent_notifications (
    user_id   uuid        not null references users (id),
    idea_date date        not null,
    sent_at   timestamptz not null,
    primary key (user_id, idea_date)
);
