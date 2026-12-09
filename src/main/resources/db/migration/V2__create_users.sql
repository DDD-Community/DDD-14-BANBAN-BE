create table users (
    id         uuid        primary key,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create table user_preferences (
    user_id           uuid        primary key references users (id),
    interest_category varchar(30) not null,
    idea_type         varchar(30) not null,
    notification_time time        not null,
    updated_at        timestamptz not null
);
