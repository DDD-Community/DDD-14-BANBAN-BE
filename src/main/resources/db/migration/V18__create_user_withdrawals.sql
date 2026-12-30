alter table users alter column nickname drop not null;

create table user_withdrawals (
    user_id    uuid         primary key references users (id),
    reasons    varchar(200) not null,
    detail     varchar(100),
    created_at timestamptz  not null
);
