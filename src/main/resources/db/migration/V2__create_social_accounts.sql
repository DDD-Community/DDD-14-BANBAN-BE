create table social_accounts (
    id               bigint generated always as identity primary key,
    user_id          bigint       not null references users (id),
    provider         varchar(20)  not null,
    provider_user_id varchar(255) not null,
    created_at       timestamptz  not null,
    unique (provider, provider_user_id)
);
