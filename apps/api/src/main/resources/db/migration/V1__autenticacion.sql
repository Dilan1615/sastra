CREATE TABLE desarrollador (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    correo VARCHAR(180) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(30) NOT NULL DEFAULT 'DESARROLLADOR',
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uk_desarrollador_correo ON desarrollador (lower(correo));

CREATE TABLE refresh_token (
    id BIGSERIAL PRIMARY KEY,
    desarrollador_id BIGINT NOT NULL REFERENCES desarrollador (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expira_en TIMESTAMPTZ NOT NULL,
    revocado BOOLEAN NOT NULL DEFAULT FALSE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_token_desarrollador ON refresh_token (desarrollador_id);
