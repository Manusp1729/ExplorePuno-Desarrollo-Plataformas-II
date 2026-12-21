-- Migración 002 · I2 (Manuel): catálogo de lugares (atractivos y negocios), imágenes,
-- responsables de negocio y solicitudes de cambio moderadas por el administrador.
-- I3 (itinerario_paradas) e I4 (resenas, favoritos) referencian lugares(id).

-- Una sola tabla para atractivos y negocios: Explorar, el mapa y las reseñas trabajan igual con ambos.
CREATE TABLE lugares (
  id               SERIAL PRIMARY KEY,
  tipo             VARCHAR(20)   NOT NULL CHECK (tipo IN ('ATRACTIVO', 'NEGOCIO')),
  categoria_id     INTEGER       NOT NULL REFERENCES categorias (id),
  nombre           VARCHAR(120)  NOT NULL,
  slug             VARCHAR(140)  NOT NULL,          -- identificador estable para los datos demo
  descripcion      TEXT          NOT NULL,
  recomendaciones  TEXT,                            -- consejos prácticos: altura, abrigo, horario
  direccion        VARCHAR(200),
  distrito         VARCHAR(80),
  latitud          NUMERIC(9, 6) NOT NULL CHECK (latitud BETWEEN -90 AND 90),
  longitud         NUMERIC(9, 6) NOT NULL CHECK (longitud BETWEEN -180 AND 180),
  horario          VARCHAR(200),
  telefono         VARCHAR(30),
  sitio_web        VARCHAR(300),
  precio_referencial VARCHAR(120),
  estado           VARCHAR(20)   NOT NULL DEFAULT 'BORRADOR'
                   CHECK (estado IN ('BORRADOR', 'PUBLICADO', 'OCULTO')),
  es_demo          BOOLEAN       NOT NULL DEFAULT FALSE,  -- la Ficha muestra "Dato de muestra"
  fuente           VARCHAR(300),                    -- de dónde salió el dato (docs/datos-demo.md)
  creado_por       INTEGER       REFERENCES usuarios (id) ON DELETE SET NULL,
  creado_en        TIMESTAMPTZ   NOT NULL DEFAULT now(),
  actualizado_en   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX lugares_slug_unico ON lugares (slug);
CREATE INDEX lugares_publicados ON lugares (estado, tipo, categoria_id);
CREATE INDEX lugares_nombre ON lugares (lower(nombre));

CREATE TABLE imagenes_lugar (
  id           SERIAL PRIMARY KEY,
  lugar_id     INTEGER       NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  url          VARCHAR(500)  NOT NULL,
  descripcion  VARCHAR(200)  NOT NULL,              -- texto para el lector de pantalla (RNF-02)
  credito      VARCHAR(200),                        -- autor y licencia de la foto
  orden        INTEGER       NOT NULL DEFAULT 0
);
CREATE INDEX imagenes_lugar_orden ON imagenes_lugar (lugar_id, orden);

-- Qué responsable puede pedir cambios sobre qué negocio. Lo asigna el administrador.
CREATE TABLE negocio_responsables (
  lugar_id      INTEGER     NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  usuario_id    INTEGER     NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
  asignado_por  INTEGER     REFERENCES usuarios (id) ON DELETE SET NULL,
  asignado_en   TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (lugar_id, usuario_id)
);
CREATE INDEX negocio_responsables_usuario ON negocio_responsables (usuario_id);

-- El responsable no edita la ficha pública: pide el cambio y el administrador lo aprueba o rechaza.
CREATE TABLE solicitudes_cambio (
  id              SERIAL PRIMARY KEY,
  lugar_id        INTEGER     NOT NULL REFERENCES lugares (id) ON DELETE CASCADE,
  usuario_id      INTEGER     REFERENCES usuarios (id) ON DELETE SET NULL,
  cambios         JSONB       NOT NULL,             -- { telefono, horario, sitioWeb, descripcion }
  estado          VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                  CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECHAZADA')),
  motivo_rechazo  VARCHAR(300),
  revisado_por    INTEGER     REFERENCES usuarios (id) ON DELETE SET NULL,
  revisado_en     TIMESTAMPTZ,
  creado_en       TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (estado <> 'RECHAZADA' OR motivo_rechazo IS NOT NULL)
);
CREATE INDEX solicitudes_cambio_estado ON solicitudes_cambio (estado, creado_en);
-- Solo una solicitud pendiente por negocio: la siguiente espera a que se revise la anterior.
CREATE UNIQUE INDEX solicitudes_cambio_una_pendiente ON solicitudes_cambio (lugar_id) WHERE estado = 'PENDIENTE';
