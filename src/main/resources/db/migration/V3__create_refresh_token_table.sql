-- src/main/resources/db/migration/V3__create_refresh_token_table.sql

CREATE TABLE refresh_token (
                               id BIGSERIAL PRIMARY KEY,
                               token VARCHAR(255) NOT NULL UNIQUE,
                               expiry_date TIMESTAMP WITH TIME ZONE NOT NULL, -- Almacena el momento exacto de su caducidad con zona horaria
                               user_id BIGINT NOT NULL,
                               CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);