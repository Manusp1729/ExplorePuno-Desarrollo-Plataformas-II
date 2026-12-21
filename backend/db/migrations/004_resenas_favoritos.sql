-- Migración 004 · Reseñas, favoritos y promedio (I4, módulos 6 y 7). Depende de usuarios (001) y lugares (002).

-- Una reseña por persona y lugar (anti-duplicado, CA-06). El administrador puede ocultarla
-- (moderación, CA-08): no se borra, deja de contar en el promedio y queda el motivo.
CREATE TABLE resenas (
  id                 SERIAL PRIMARY KEY,
  lugar_id           INTEGER       NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  usuario_id         INTEGER       NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  calificacion       SMALLINT      NOT NULL CHECK (calificacion BETWEEN 1 AND 5),
  comentario         VARCHAR(1000) NOT NULL,
  estado             VARCHAR(10)   NOT NULL DEFAULT 'VISIBLE' CHECK (estado IN ('VISIBLE', 'OCULTA')),
  motivo_moderacion  VARCHAR(300),
  creado_en          TIMESTAMPTZ   NOT NULL DEFAULT now(),
  actualizado_en     TIMESTAMPTZ   NOT NULL DEFAULT now(),
  UNIQUE (lugar_id, usuario_id),
  CHECK (estado = 'VISIBLE' OR motivo_moderacion IS NOT NULL)
);
CREATE INDEX resenas_lugar_estado ON resenas (lugar_id, estado, creado_en DESC);

-- Promedio y total por lugar, solo con las reseñas visibles (RF-11). La usa utils/lugares.js.
CREATE VIEW vista_promedio_lugar AS
  SELECT lugar_id, round(avg(calificacion)::numeric, 1) AS promedio, count(*)::int AS total
    FROM resenas
   WHERE estado = 'VISIBLE'
   GROUP BY lugar_id;

-- Favoritos del usuario (RF-09). Están en el servidor: siguen ahí al reiniciar o cambiar de teléfono (CA-05).
CREATE TABLE favoritos (
  usuario_id  INTEGER     NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  lugar_id    INTEGER     NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  creado_en   TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (usuario_id, lugar_id)
);
CREATE INDEX favoritos_lugar ON favoritos (lugar_id);
