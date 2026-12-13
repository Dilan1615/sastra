CREATE TABLE proyecto (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(160) NOT NULL,
    url_repositorio VARCHAR(500) NOT NULL,
    tecnologia VARCHAR(80) NOT NULL,
    propietario_id BIGINT REFERENCES desarrollador (id),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE proyecto_revisor (
    proyecto_id BIGINT NOT NULL REFERENCES proyecto (id) ON DELETE CASCADE,
    desarrollador_id BIGINT NOT NULL REFERENCES desarrollador (id) ON DELETE CASCADE,
    PRIMARY KEY (proyecto_id, desarrollador_id)
);

CREATE TABLE autorizacion (
    id BIGSERIAL PRIMARY KEY,
    proyecto_id BIGINT NOT NULL REFERENCES proyecto (id) ON DELETE CASCADE,
    desarrollador_id BIGINT NOT NULL REFERENCES desarrollador (id),
    fecha DATE NOT NULL,
    fecha_vencimiento DATE NOT NULL,
    estado VARCHAR(20) NOT NULL,
    documento_pdf BYTEA NOT NULL,
    hash_sha256 VARCHAR(64) NOT NULL,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_autorizacion_proyecto ON autorizacion (proyecto_id);
CREATE INDEX idx_autorizacion_estado ON autorizacion (estado);

CREATE TABLE autorizacion_rama (
    id BIGSERIAL PRIMARY KEY,
    autorizacion_id BIGINT NOT NULL REFERENCES autorizacion (id) ON DELETE CASCADE,
    proyecto_id BIGINT NOT NULL REFERENCES proyecto (id) ON DELETE CASCADE,
    rama VARCHAR(255) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX uk_autorizacion_rama_activa ON autorizacion_rama (proyecto_id, rama) WHERE activa;
CREATE INDEX idx_autorizacion_rama_autorizacion ON autorizacion_rama (autorizacion_id);
