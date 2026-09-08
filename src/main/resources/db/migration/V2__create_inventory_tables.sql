-- V2: Bang User/Role va Inventory (Hotel, Amenity, RoomType, Room)

CREATE TABLE IF NOT EXISTS role (
                      id          BIGSERIAL PRIMARY KEY,
                      name        VARCHAR(30) NOT NULL UNIQUE,
                      created_at  TIMESTAMP NOT NULL DEFAULT now(),
                      updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS hotel (
                       id          BIGSERIAL PRIMARY KEY,
                       name        VARCHAR(200) NOT NULL,
                       address     VARCHAR(300) NOT NULL,
                       phone       VARCHAR(20),
                       is_active   BOOLEAN NOT NULL DEFAULT TRUE,
                       created_at  TIMESTAMP NOT NULL DEFAULT now(),
                       updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS app_user (
                          id                  BIGSERIAL PRIMARY KEY,
                          full_name           VARCHAR(150) NOT NULL,
                          email               VARCHAR(150) NOT NULL UNIQUE,
                          password_hash       VARCHAR(255) NOT NULL,
                          phone               VARCHAR(20),
                          status              VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED',
                          role_id             BIGINT NOT NULL REFERENCES role (id),
                          assigned_hotel_id   BIGINT REFERENCES hotel (id),
                          created_at          TIMESTAMP NOT NULL DEFAULT now(),
                          updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'app_user'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_app_user_role'
    ) THEN
        EXECUTE 'CREATE INDEX idx_app_user_role ON app_user (role_id)';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'app_user'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_app_user_assigned_hotel'
    ) THEN
        EXECUTE 'CREATE INDEX idx_app_user_assigned_hotel ON app_user (assigned_hotel_id)';
    END IF;
END
$$;

CREATE TABLE IF NOT EXISTS amenity (
                         id          BIGSERIAL PRIMARY KEY,
                         name        VARCHAR(100) NOT NULL UNIQUE,
                         icon        VARCHAR(100),
                         created_at  TIMESTAMP NOT NULL DEFAULT now(),
                         updated_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS room_type (
                           id                  BIGSERIAL PRIMARY KEY,
                           hotel_id            BIGINT NOT NULL REFERENCES hotel (id),
                           name                VARCHAR(150) NOT NULL,
                           description         TEXT,
                           standard_occupancy  INT NOT NULL,
                           max_occupancy       INT NOT NULL,
                           created_at          TIMESTAMP NOT NULL DEFAULT now(),
                           updated_at          TIMESTAMP NOT NULL DEFAULT now()
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'room_type'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_room_type_hotel'
    ) THEN
        EXECUTE 'CREATE INDEX idx_room_type_hotel ON room_type (hotel_id)';
    END IF;
END
$$;

CREATE TABLE IF NOT EXISTS room_type_amenity (
                                   room_type_id    BIGINT NOT NULL REFERENCES room_type (id) ON DELETE CASCADE,
                                   amenity_id      BIGINT NOT NULL REFERENCES amenity (id) ON DELETE CASCADE,
                                   PRIMARY KEY (room_type_id, amenity_id)
);

CREATE TABLE IF NOT EXISTS room (
                      id              BIGSERIAL PRIMARY KEY,
                      room_type_id    BIGINT NOT NULL REFERENCES room_type (id),
                      room_number     VARCHAR(20) NOT NULL,
                      floor           INT,
                      status          VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
                      created_at      TIMESTAMP NOT NULL DEFAULT now(),
                      updated_at      TIMESTAMP NOT NULL DEFAULT now(),
                      CONSTRAINT uq_room_type_number UNIQUE (room_type_id, room_number)
);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_tables
        WHERE schemaname = current_schema()
          AND tablename = 'room'
          AND tableowner = current_user
    ) AND NOT EXISTS (
        SELECT 1
        FROM pg_indexes
        WHERE schemaname = current_schema()
          AND indexname = 'idx_room_room_type'
    ) THEN
        EXECUTE 'CREATE INDEX idx_room_room_type ON room (room_type_id)';
    END IF;
END
$$;

-- Seed 3 role mac dinh dung cho phan quyen (muc 6.1 tai lieu thiet ke)
INSERT INTO role (name)
VALUES ('ROLE_GUEST'), ('ROLE_STAFF'), ('ROLE_ADMIN')
ON CONFLICT (name) DO NOTHING;
