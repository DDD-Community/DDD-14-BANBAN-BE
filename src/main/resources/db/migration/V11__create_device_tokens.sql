create table device_tokens (
    id         uuid        primary key,
    user_id    uuid        not null references users (id),
    token      text        not null unique,
    platform   varchar(10) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create index device_tokens_user_id_idx on device_tokens (user_id);
