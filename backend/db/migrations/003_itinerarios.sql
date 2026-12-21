-- Migración 003 · Itinerarios (I3, módulo 5). Depende de usuarios (001) y lugares (002).
-- Un itinerario es de un solo usuario: toda consulta filtra por usuario_id (CA-07).

CREATE TABLE itinerarios (
  id              SERIAL PRIMARY KEY,
  usuario_id      INTEGER      NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  nombre          VARCHAR(100) NOT NULL,
  fecha           DATE         NOT NULL,            -- día de la visita: ordena la vista de agenda
  notas           VARCHAR(500),
  creado_en       TIMESTAMPTZ  NOT NULL DEFAULT now(),
  actualizado_en  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX itinerarios_usuario_fecha ON itinerarios (usuario_id, fecha);

-- Paradas en orden. Un lugar aparece una sola vez por itinerario.
CREATE TABLE itinerario_paradas (
  id             SERIAL PRIMARY KEY,
  itinerario_id  INTEGER      NOT NULL REFERENCES itinerarios (id) ON DELETE CASCADE,
  lugar_id       INTEGER      NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  orden          INTEGER      NOT NULL CHECK (orden >= 1),
  nota           VARCHAR(300),
  visitado       BOOLEAN      NOT NULL DEFAULT FALSE,
  creado_en      TIMESTAMPTZ  NOT NULL DEFAULT now(),
  UNIQUE (itinerario_id, lugar_id)
);
CREATE INDEX itinerario_paradas_orden ON itinerario_paradas (itinerario_id, orden);
