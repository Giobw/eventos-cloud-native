-- =====================================================================================
-- Variante Oracle (Oracle Cloud Autonomous Database / Oracle 12c+) del mismo esquema.
-- El despliegue final usa Amazon RDS PostgreSQL (ver ../02_esquema_postgres.sql); este script se incluye porque
-- el enunciado menciona Oracle: el proyecto incluye el driver ojdbc11 y funciona cambiando solo DB_URL, DB_USER y
-- DB_PASSWORD (por ejemplo jdbc:oracle:thin:@<alias>_high?TNS_ADMIN=<wallet>).
-- =====================================================================================

CREATE TABLE eventos (
    id                   NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo               VARCHAR2(50)   NOT NULL UNIQUE,
    nombre               VARCHAR2(120)  NOT NULL,
    fecha                TIMESTAMP      NOT NULL,
    precio               NUMBER(12, 2)  NOT NULL,
    entradas_disponibles NUMBER(10)     NOT NULL
);

CREATE TABLE compras (
    id              NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    evento_id       NUMBER         NOT NULL,
    evento_codigo   VARCHAR2(50)   NOT NULL,
    evento_nombre   VARCHAR2(120)  NOT NULL,
    evento_fecha    TIMESTAMP      NOT NULL,
    user_id         VARCHAR2(50)   NOT NULL,
    user_name       VARCHAR2(120)  NOT NULL,
    cantidad        NUMBER(10)     NOT NULL,
    precio_unitario NUMBER(12, 2)  NOT NULL,
    total           NUMBER(14, 2)  NOT NULL,
    created_at      TIMESTAMP      NOT NULL
);

CREATE TABLE tickets (
    id             NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code           VARCHAR2(36)   NOT NULL UNIQUE,
    event_id       VARCHAR2(50)   NOT NULL,
    event_name     VARCHAR2(120)  NOT NULL,
    user_id        VARCHAR2(50)   NOT NULL,
    user_name      VARCHAR2(120)  NOT NULL,
    seat           VARCHAR2(20),
    price          NUMBER(12, 2)  NOT NULL,
    status         VARCHAR2(20)   NOT NULL CHECK (status IN ('RESERVADO', 'VENDIDO')),
    file_name      VARCHAR2(100),
    efs_path       VARCHAR2(300),
    s3key          VARCHAR2(300),
    uploaded_tos3  NUMBER(1)      NOT NULL,
    created_at     TIMESTAMP      NOT NULL,
    updated_at     TIMESTAMP
);

CREATE TABLE mensajes_cola (
    id          NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    message_id  VARCHAR2(36)   NOT NULL UNIQUE,
    tipo        VARCHAR2(30)   NOT NULL,
    compra_id   NUMBER,
    ticket_id   NUMBER,
    event_id    VARCHAR2(50),
    user_id     VARCHAR2(50),
    payload     VARCHAR2(4000) NOT NULL,
    occurred_at TIMESTAMP      NOT NULL,
    saved_at    TIMESTAMP      NOT NULL
);

INSERT INTO eventos (codigo, nombre, fecha, precio, entradas_disponibles)
VALUES ('EVT-001', 'Concierto Rock Santiago', TIMESTAMP '2027-01-15 20:00:00', 25000, 200);
INSERT INTO eventos (codigo, nombre, fecha, precio, entradas_disponibles)
VALUES ('EVT-002', 'Festival de Jazz Valparaíso', TIMESTAMP '2027-02-06 19:30:00', 18000, 150);
INSERT INTO eventos (codigo, nombre, fecha, precio, entradas_disponibles)
VALUES ('EVT-003', 'Obra de Teatro: La Pérgola', TIMESTAMP '2027-02-20 21:00:00', 12000, 80);
COMMIT;
