-- Migración 005 · Reportes de reseñas (I4, módulo 8). Depende de reseñas (004) y usuarios (001).

-- Un reporte por persona y reseña. Queda pendiente (atendido_en NULL) hasta que el administrador
-- modera la reseña: la oculta o decide dejarla visible (flujo §7, paso 7).
CREATE TABLE reportes_resena (
  resena_id    INTEGER      NOT NULL REFERENCES resenas (id) ON DELETE CASCADE,
  usuario_id   INTEGER      NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  motivo       VARCHAR(20)  NOT NULL CHECK (motivo IN ('OFENSIVA', 'SPAM', 'FUERA_DE_TEMA', 'FALSA', 'OTRO')),
  detalle      VARCHAR(300),
  creado_en    TIMESTAMPTZ  NOT NULL DEFAULT now(),
  atendido_en  TIMESTAMPTZ,
  PRIMARY KEY (resena_id, usuario_id),
  CHECK (motivo <> 'OTRO' OR detalle IS NOT NULL)
);
CREATE INDEX reportes_resena_pendientes ON reportes_resena (resena_id) WHERE atendido_en IS NULL;
