ALTER TABLE users ADD COLUMN nickname varchar(10);

WITH numbered_users AS (
    SELECT id, row_number() OVER (ORDER BY id) AS nickname_number
    FROM users
)
UPDATE users
SET nickname = '유저' || lpad(to_hex(numbered_users.nickname_number), 8, '0')
FROM numbered_users
WHERE users.id = numbered_users.id;

ALTER TABLE users
    ALTER COLUMN nickname SET NOT NULL,
    ADD CONSTRAINT users_nickname_length CHECK (char_length(nickname) BETWEEN 2 AND 10),
    ADD CONSTRAINT users_nickname_key UNIQUE (nickname);
