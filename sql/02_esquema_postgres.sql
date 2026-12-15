-- =====================================================================================
-- 02 · Esquema de tablas (Amazon RDS PostgreSQL) — ejecutar conectado a la base eftdb
-- Es el mismo esquema que los microservicios crean solos con JPA (ddl-auto=update).
-- Tablas por microservicio:
--   eventos-service : eventos, compras
--   tickets-service : tickets
--   bff-service     : mensajes_cola   (mensajes consumidos de la cola 1 de RabbitMQ)
-- =====================================================================================

CREATE TABLE IF NOT EXISTS eventos (
    id                   BIGSERIAL      PRIMARY KEY,
    codigo               VARCHAR(50)    NOT NULL UNIQUE,
    nombre               VARCHAR(120)   NOT NULL,
    fecha                TIMESTAMP      NOT NULL,
    precio               NUMERIC(12, 2) NOT NULL,
    entradas_disponibles INTEGER        NOT NULL
);

CREATE TABLE IF NOT EXISTS compras (
    id              BIGSERIAL      PRIMARY KEY,
    evento_id       BIGINT         NOT NULL,
    evento_codigo   VARCHAR(50)    NOT NULL,
    evento_nombre   VARCHAR(120)   NOT NULL,
    evento_fecha    TIMESTAMP      NOT NULL,
    user_id         VARCHAR(50)    NOT NULL,
    user_name       VARCHAR(120)   NOT NULL,
    cantidad        INTEGER        NOT NULL,
    precio_unitario NUMERIC(12, 2) NOT NULL,
    total           NUMERIC(14, 2) NOT NULL,
    created_at      TIMESTAMP      NOT NULL
);

CREATE TABLE IF NOT EXISTS tickets (
    id             BIGSERIAL      PRIMARY KEY,
    code           VARCHAR(36)    NOT NULL UNIQUE,
    event_id       VARCHAR(50)    NOT NULL,
    event_name     VARCHAR(120)   NOT NULL,
    user_id        VARCHAR(50)    NOT NULL,
    user_name      VARCHAR(120)   NOT NULL,
    seat           VARCHAR(20),
    price          NUMERIC(12, 2) NOT NULL,
    status         VARCHAR(20)    NOT NULL CHECK (status IN ('RESERVADO', 'VENDIDO')),
    file_name      VARCHAR(100),
    efs_path       VARCHAR(300),
    s3_key         VARCHAR(300),
    uploaded_to_s3 BOOLEAN        NOT NULL,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP
);

CREATE TABLE IF NOT EXISTS mensajes_cola (
    id          BIGSERIAL     PRIMARY KEY,
    message_id  VARCHAR(36)   NOT NULL UNIQUE,
    tipo        VARCHAR(30)   NOT NULL,
    compra_id   BIGINT,
    ticket_id   BIGINT,
    event_id    VARCHAR(50),
    user_id     VARCHAR(50),
    payload     VARCHAR(4000) NOT NULL,
    occurred_at TIMESTAMP     NOT NULL,
    saved_at    TIMESTAMP     NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_compras_user   ON compras (user_id);
CREATE INDEX IF NOT EXISTS idx_tickets_event  ON tickets (event_id);
CREATE INDEX IF NOT EXISTS idx_tickets_user   ON tickets (user_id);
