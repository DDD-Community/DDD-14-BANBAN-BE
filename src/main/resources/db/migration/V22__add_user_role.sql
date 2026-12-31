ALTER TABLE users
    ADD COLUMN role varchar(16) NOT NULL DEFAULT 'USER',
    ADD CONSTRAINT users_role_check CHECK (role IN ('USER', 'ADMIN'));
