-- Migración 001 · I1 (Gabriel): usuarios, categorías, auditoría y sesiones cerradas.
-- Las migraciones 002 a 004 de los demás módulos pueden usar usuarios(id) y categorias(id).

CREATE TABLE usuarios (
  id                  SERIAL PRIMARY KEY,
  nombre              VARCHAR(100) NOT NULL,
  correo              VARCHAR(255) NOT NULL,
  clave_hash          TEXT         NOT NULL,          -- bcrypt; nunca la contraseña en texto claro
  rol                 VARCHAR(20)  NOT NULL DEFAULT 'USUARIO'
                      CHECK (rol IN ('USUARIO', 'RESPONSABLE', 'ADMIN')),
  activo              BOOLEAN      NOT NULL DEFAULT TRUE,
  debe_cambiar_clave  BOOLEAN      NOT NULL DEFAULT FALSE,  -- TRUE después de una clave temporal
  sesiones_desde      TIMESTAMPTZ  NOT NULL DEFAULT '1970-01-01',  -- tokens emitidos antes no valen
  es_demo             BOOLEAN      NOT NULL DEFAULT FALSE,
  creado_en           TIMESTAMPTZ  NOT NULL DEFAULT now(),
  actualizado_en      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Correo único sin importar mayúsculas.
CREATE UNIQUE INDEX usuarios_correo_unico ON usuarios (lower(correo));

CREATE TABLE categorias (
  id              SERIAL PRIMARY KEY,
  nombre          VARCHAR(60)  NOT NULL,
  slug            VARCHAR(70)  NOT NULL,
  tipo            VARCHAR(20)  NOT NULL CHECK (tipo IN ('ATRACTIVO', 'NEGOCIO')),
  descripcion     VARCHAR(300),
  activa          BOOLEAN      NOT NULL DEFAULT TRUE,
  creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
  actualizado_en  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX categorias_nombre_unico ON categorias (lower(nombre));
CREATE UNIQUE INDEX categorias_slug_unico ON categorias (slug);

-- Toda acción de administración deja un registro (RF-14). La usan también I2 e I4 con audit().
CREATE TABLE auditoria (
  id          BIGSERIAL PRIMARY KEY,
  usuario_id  INTEGER     REFERENCES usuarios (id) ON DELETE SET NULL,
  accion      VARCHAR(60) NOT NULL,
  entidad     VARCHAR(40) NOT NULL,
  entidad_id  TEXT,
  detalle     JSONB,
  creado_en   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX auditoria_entidad ON auditoria (entidad, entidad_id);

-- Tokens cerrados con /auth/logout antes de vencer. Se limpian solos al vencer.
CREATE TABLE sesiones_revocadas (
  jti         UUID        PRIMARY KEY,
  usuario_id  INTEGER     NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  expira_en   TIMESTAMPTZ NOT NULL
);
