// Datos demo de I2: 10 atractivos reales de Puno y negocios ficticios de las cuatro clases.
// Se puede correr varias veces: cada lugar se identifica por su slug y no se duplica.
// La fuente de cada dato y lo que falta comprobar está en docs/datos-demo.md.

const FUENTE_ATRACTIVO = 'Texto del Grupo 9; coordenadas por comprobar en OpenStreetMap (ver docs/datos-demo.md)';
const FUENTE_NEGOCIO = 'Negocio ficticio creado para la demostración';

// Atractivos reales: es_demo = FALSE porque el lugar existe; el texto lo redactó el grupo.
const ATRACTIVOS = [
  {
    slug: 'islas-flotantes-de-los-uros',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/d/dc/Uros3.jpg/1280px-Uros3.jpg',
        descripcion: 'Vista de las islas flotantes de los Uros',
        credito: 'Cmunozjugo, CC BY-SA 3.0, vía Wikimedia Commons',
      },
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/4/48/Uros-floating-islands-puno-peru-aerial.jpg/1280px-Uros-floating-islands-puno-peru-aerial.jpg',
        descripcion: 'Las islas de los Uros vistas desde el aire',
        credito: 'Gentle, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Islas flotantes de los Uros',
    categoria: 'naturaleza-y-lago',
    distrito: 'Puno',
    direccion: 'Bahía de Puno, a unos 30 minutos en lancha desde el muelle',
    latitud: -15.8189, longitud: -69.9689,
    descripcion: 'Islas artificiales construidas con capas de totora sobre el lago Titicaca. Las familias uros muestran cómo levantan sus islas, sus casas y sus balsas, y ofrecen artesanía.',
    recomendaciones: 'Lleva abrigo y bloqueador: en el lago el sol es fuerte y el viento frío. Ten sencillo para la artesanía y el paseo en balsa de totora.',
    horario: 'Salidas de lancha desde el muelle de Puno por la mañana (referencial)',
  },
  {
    slug: 'isla-taquile',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/b/ba/Peru_Isla_Taquile.jpg/1280px-Peru_Isla_Taquile.jpg',
        descripcion: 'Isla Taquile en el lago Titicaca',
        credito: 'Unukorno, CC BY 3.0, vía Wikimedia Commons',
      },
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/a/a1/Taquile_from_Amantani.jpg/1280px-Taquile_from_Amantani.jpg',
        descripcion: 'Taquile vista desde Amantaní',
        credito: 'Ingo Mehling, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Isla Taquile',
    categoria: 'turismo-vivencial',
    distrito: 'Puno',
    direccion: 'Lago Titicaca, a unas 3 horas en lancha desde Puno',
    latitud: -15.7700, longitud: -69.6850,
    descripcion: 'Isla quechua conocida por su arte textil, reconocido por la UNESCO como Patrimonio Cultural Inmaterial. Tiene caminos de piedra, terrazas y vistas amplias del lago.',
    recomendaciones: 'La subida al pueblo es empinada y está sobre los 3800 m: camina despacio y lleva agua. Respeta las costumbres de la comunidad y pide permiso antes de tomar fotos.',
    horario: 'Excursión de día completo desde Puno (referencial)',
  },
  {
    slug: 'isla-amantani',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/5/5d/Atardecer_en_el_Apu_Pachatata%2C_2023.jpg/1280px-Atardecer_en_el_Apu_Pachatata%2C_2023.jpg',
        descripcion: 'Atardecer en el Apu Pachatata, Amantaní',
        credito: 'Abelchristian111, CC BY 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Isla Amantaní',
    categoria: 'turismo-vivencial',
    distrito: 'Puno',
    direccion: 'Lago Titicaca, a unas 3 horas y media en lancha desde Puno',
    latitud: -15.6600, longitud: -69.7100,
    descripcion: 'Isla donde las familias reciben visitantes para pasar la noche en sus casas. En lo alto están los templos de Pachatata y Pachamama, con vista al atardecer sobre el lago.',
    recomendaciones: 'Si te quedas a dormir, lleva linterna, ropa de abrigo y algunos víveres para compartir con la familia que te recibe.',
    horario: 'Excursión de dos días desde Puno (referencial)',
  },
  {
    slug: 'complejo-arqueologico-de-sillustani',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/3/37/05_Sillustani_Peru_3399_%2814955981029%29.jpg/1280px-05_Sillustani_Peru_3399_%2814955981029%29.jpg',
        descripcion: 'Chullpas de Sillustani junto a la laguna Umayo',
        credito: 'bobistraveling, CC BY 2.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Complejo arqueológico de Sillustani',
    categoria: 'arqueologia',
    distrito: 'Atuncolla',
    direccion: 'Península de la laguna Umayo, a unos 34 km de Puno',
    latitud: -15.7208, longitud: -70.1578,
    descripcion: 'Necrópolis de torres funerarias o chullpas de las culturas colla e inca, junto a la laguna Umayo. Las chullpas más grandes superan los 10 metros de alto.',
    recomendaciones: 'Ve por la tarde para ver el atardecer sobre la laguna. Lleva gorro y casaca: el viento es fuerte en la península.',
    horario: 'Todos los días, de día (referencial; confirmar en el lugar)',
  },
  {
    slug: 'complejo-arqueologico-de-cutimbo',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/3/36/Chullpas_of_Cutimbo_in_Peru.jpg/1280px-Chullpas_of_Cutimbo_in_Peru.jpg',
        descripcion: 'Chullpas de Cutimbo',
        credito: 'BrunoLocatelli, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Complejo arqueológico de Cutimbo',
    categoria: 'arqueologia',
    distrito: 'Pichacani',
    direccion: 'Carretera Puno–Moquegua, a unos 20 km de Puno',
    latitud: -15.9600, longitud: -70.0760,
    descripcion: 'Meseta volcánica con chullpas de piedra labrada y pinturas rupestres. Es menos visitado que Sillustani y tiene una vista amplia del altiplano.',
    recomendaciones: 'Hay que subir a pie hasta la meseta: lleva zapatillas cómodas, agua y protección solar. Mejor ir acompañado.',
    horario: 'Todos los días, de día (referencial; confirmar en el lugar)',
  },
  {
    slug: 'catedral-de-puno',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/7/77/Bas%C3%ADlica_Catedral_de_Puno_01.jpg/1280px-Bas%C3%ADlica_Catedral_de_Puno_01.jpg',
        descripcion: 'Basílica Catedral de Puno',
        credito: 'Omar Vega Ramos, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Catedral Basílica San Carlos Borromeo',
    categoria: 'iglesias-y-arquitectura',
    distrito: 'Puno',
    direccion: 'Plaza de Armas de Puno',
    latitud: -15.8403, longitud: -70.0283,
    descripcion: 'Catedral de piedra del siglo XVIII con una fachada barroca mestiza tallada en piedra. Está frente a la Plaza de Armas, en el centro histórico de la ciudad.',
    recomendaciones: 'Es un templo en uso: visita fuera de las misas y guarda silencio. Desde la plaza se llega caminando al Arco Deustua.',
    horario: 'Mañana y tarde, fuera de las misas (referencial)',
  },
  {
    slug: 'arco-deustua',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/b/b0/Arco_Deustua_Puno.jpg/1280px-Arco_Deustua_Puno.jpg',
        descripcion: 'Arco Deustua, Puno',
        credito: 'Jordan Israel, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Arco Deustua',
    categoria: 'iglesias-y-arquitectura',
    distrito: 'Puno',
    direccion: 'Jr. Independencia, cerca de la Plaza de Armas',
    latitud: -15.8380, longitud: -70.0290,
    descripcion: 'Arco de piedra levantado en homenaje a los patriotas de las batallas de Junín y Ayacucho. Junto a él empiezan las escaleras hacia el mirador Kuntur Wasi.',
    recomendaciones: 'Combina la visita con la Catedral y el mirador. Lleva agua si piensas subir las escaleras.',
    horario: 'Espacio abierto, todo el día',
  },
  {
    slug: 'museo-carlos-dreyer',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/7/76/Museo_Carlos_Dreyer_en_Puno_01.jpg/1280px-Museo_Carlos_Dreyer_en_Puno_01.jpg',
        descripcion: 'Museo Municipal Carlos Dreyer',
        credito: 'Omar Vega Ramos, CC BY-SA 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Museo Municipal Carlos Dreyer',
    categoria: 'museos-y-cultura',
    distrito: 'Puno',
    direccion: 'Jr. Conde de Lemos, a media cuadra de la Plaza de Armas',
    latitud: -15.8409, longitud: -70.0278,
    descripcion: 'Museo con piezas arqueológicas de las culturas del altiplano, platería, pintura y la colección que reunió el pintor Carlos Dreyer.',
    recomendaciones: 'Calcula una hora para la visita. Pregunta por la entrada con descuento para estudiantes.',
    horario: 'Lunes a sábado (referencial; confirmar en el museo)',
  },
  {
    slug: 'buque-museo-yavari',
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/a/a7/Ship_MN_Yavari_1862%2C_in_Lake_Titicaca%2C_Puno%2C_Peru%2C_2010_a.jpg/1280px-Ship_MN_Yavari_1862%2C_in_Lake_Titicaca%2C_Puno%2C_Peru%2C_2010_a.jpg',
        descripcion: 'Buque Yavari en el lago Titicaca',
        credito: 'Nils Öberg, CC0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Buque museo Yavari',
    categoria: 'museos-y-cultura',
    distrito: 'Puno',
    direccion: 'Orilla del lago, avenida Sesquicentenario',
    latitud: -15.8236, longitud: -70.0048,
    descripcion: 'Barco de vapor del siglo XIX que llegó por piezas desde Inglaterra y se armó a orillas del Titicaca. Hoy es un museo flotante que se puede recorrer por dentro.',
    recomendaciones: 'Está fuera del centro: ve en taxi o mototaxi. La visita guiada cuenta la historia del traslado del barco.',
    horario: 'Todos los días (referencial; confirmar en el lugar)',
  },
  {
    slug: 'mirador-kuntur-wasi',
    // Fotos del «Registro fotográfico de Puno, noviembre 2023» de Wikimedia Perú (ver docs/datos-demo.md).
    imagenes: [
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/4/4d/Mirador_Kuntur_Wasi%2C_Puno_05.jpg/1280px-Mirador_Kuntur_Wasi%2C_Puno_05.jpg',
        descripcion: 'Escultura del cóndor del mirador Kuntur Wasi con la ciudad y el lago Titicaca al fondo',
        credito: 'Ordzonhyd Rudyard Tarco Palomino (Wikimedia Perú), CC BY 4.0, vía Wikimedia Commons',
      },
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/7/71/Mirador_Kuntur_Wasi%2C_Puno_04.jpg/1280px-Mirador_Kuntur_Wasi%2C_Puno_04.jpg',
        descripcion: 'El cóndor de Kuntur Wasi sobre su torre',
        credito: 'Ordzonhyd Rudyard Tarco Palomino (Wikimedia Perú), CC BY 4.0, vía Wikimedia Commons',
      },
      {
        url: 'https://upload.wikimedia.org/wikipedia/commons/thumb/6/6b/Mirador_Kuntur_Wasi%2C_Puno_09.jpg/1280px-Mirador_Kuntur_Wasi%2C_Puno_09.jpg',
        descripcion: 'La ciudad de Puno y la bahía vistas desde el mirador Kuntur Wasi',
        credito: 'Ordzonhyd Rudyard Tarco Palomino (Wikimedia Perú), CC BY 4.0, vía Wikimedia Commons',
      },
    ],
    nombre: 'Mirador Kuntur Wasi',
    categoria: 'miradores',
    distrito: 'Puno',
    direccion: 'Cerro sobre el centro de Puno, subiendo las escaleras desde el Arco Deustua',
    latitud: -15.8350, longitud: -70.0340,
    descripcion: 'Mirador con la escultura de un cóndor desde el que se ve la ciudad de Puno, la bahía y el lago Titicaca.',
    recomendaciones: 'Son más de 600 escalones a gran altura: sube despacio y descansa. Ve de día y acompañado.',
    horario: 'Espacio abierto; se recomienda ir de día',
  },
];

// Negocios ficticios de las cuatro clases. es_demo = TRUE: la Ficha los marca como dato de muestra.
// El restaurante es del responsable demo; el café oculto sirve para probar que no se publica.
const NEGOCIOS = [
  {
    slug: 'demo-restaurante-totora',
    nombre: 'Restaurante La Totora (demo)',
    categoria: 'restaurante',
    distrito: 'Puno',
    direccion: 'Jr. Lima 000, Puno (dirección ficticia)',
    latitud: -15.8420, longitud: -70.0265,
    descripcion: 'Restaurante de comida típica del altiplano: trucha frita, quinua y sopas. Negocio ficticio para la demostración.',
    horario: 'Lunes a domingo, 11:00 a 22:00',
    telefono: '+51 951 000 001',
    sitio_web: 'https://example.com/la-totora',
    precio_referencial: 'Platos desde S/ 20',
    responsable: 'responsable@explorepuno.pe',
  },
  {
    slug: 'demo-hostal-lago-azul',
    nombre: 'Hostal Lago Azul (demo)',
    categoria: 'hospedaje',
    distrito: 'Puno',
    direccion: 'Jr. Puno 000, Puno (dirección ficticia)',
    latitud: -15.8395, longitud: -70.0250,
    descripcion: 'Hostal familiar a tres cuadras de la Plaza de Armas, con agua caliente y desayuno. Negocio ficticio para la demostración.',
    horario: 'Recepción las 24 horas',
    telefono: '+51 951 000 002',
    sitio_web: 'https://example.com/lago-azul',
    precio_referencial: 'Habitación doble desde S/ 90',
  },
  {
    slug: 'demo-lanchas-titicaca',
    nombre: 'Lanchas Titicaca (demo)',
    categoria: 'transporte',
    distrito: 'Puno',
    direccion: 'Muelle de Puno, caseta 0 (dirección ficticia)',
    latitud: -15.8330, longitud: -70.0170,
    descripcion: 'Traslados en lancha a los Uros, Taquile y Amantaní. Negocio ficticio para la demostración.',
    horario: 'Salidas de 7:00 a 16:00',
    telefono: '+51 951 000 003',
    sitio_web: null,
    precio_referencial: 'Uros ida y vuelta desde S/ 25',
  },
  {
    slug: 'demo-guias-altiplano',
    nombre: 'Guías del Altiplano (demo)',
    categoria: 'servicio-turistico',
    distrito: 'Puno',
    direccion: 'Jr. Deustua 000, Puno (dirección ficticia)',
    latitud: -15.8400, longitud: -70.0295,
    descripcion: 'Agencia de guías locales para Sillustani, Cutimbo y el centro histórico. Negocio ficticio para la demostración.',
    horario: 'Lunes a sábado, 8:00 a 19:00',
    telefono: '+51 951 000 004',
    sitio_web: 'https://example.com/guias-altiplano',
    precio_referencial: 'Tour a Sillustani desde S/ 40',
  },
  {
    slug: 'demo-cafe-cerrado',
    nombre: 'Café El Mirador (demo, oculto)',
    categoria: 'restaurante',
    distrito: 'Puno',
    direccion: 'Jr. Arequipa 000, Puno (dirección ficticia)',
    latitud: -15.8410, longitud: -70.0300,
    descripcion: 'Negocio ficticio en estado OCULTO: no debe aparecer en Explorar ni en la Ficha.',
    horario: 'Cerrado temporalmente',
    telefono: '+51 951 000 005',
    sitio_web: null,
    precio_referencial: null,
    estado: 'OCULTO',
  },
];

async function idCategoria(db, slug) {
  const { rows } = await db.query('SELECT id FROM categorias WHERE slug = $1', [slug]);
  if (!rows[0]) throw new Error(`Falta la categoría ${slug}: corre antes los datos demo de I1`);
  return rows[0].id;
}

async function insertarLugar(db, tipo, lugar, { esDemo, fuente }) {
  const categoriaId = await idCategoria(db, lugar.categoria);
  const { rows } = await db.query(
    `INSERT INTO lugares (tipo, categoria_id, nombre, slug, descripcion, recomendaciones, direccion, distrito,
                          latitud, longitud, horario, telefono, sitio_web, precio_referencial, estado, es_demo, fuente)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17)
     ON CONFLICT (slug) DO NOTHING
     RETURNING id`,
    [
      tipo, categoriaId, lugar.nombre, lugar.slug, lugar.descripcion, lugar.recomendaciones ?? null,
      lugar.direccion ?? null, lugar.distrito ?? null, lugar.latitud, lugar.longitud, lugar.horario ?? null,
      lugar.telefono ?? null, lugar.sitio_web ?? null, lugar.precio_referencial ?? null,
      lugar.estado ?? 'PUBLICADO', esDemo, fuente,
    ],
  );
  // Si ya existía, sus datos no se tocan: así una edición hecha por el administrador no se pierde al volver a sembrar.
  // Solo se le agregan las fotos si todavía no tiene ninguna (bases creadas antes de que hubiera fotos).
  const id = rows[0]?.id ?? (await db.query('SELECT id FROM lugares WHERE slug = $1', [lugar.slug])).rows[0].id;
  const { rows: fotos } = await db.query('SELECT 1 FROM imagenes_lugar WHERE lugar_id = $1 LIMIT 1', [id]);
  if (fotos.length === 0) {
    for (const [orden, imagen] of (lugar.imagenes ?? []).entries()) {
      await db.query(
        'INSERT INTO imagenes_lugar (lugar_id, url, descripcion, credito, orden) VALUES ($1, $2, $3, $4, $5)',
        [id, imagen.url, imagen.descripcion, imagen.credito ?? null, orden],
      );
    }
  }
  return rows[0] ? id : null;
}

async function sembrar(db) {
  for (const atractivo of ATRACTIVOS) {
    await insertarLugar(db, 'ATRACTIVO', atractivo, { esDemo: false, fuente: FUENTE_ATRACTIVO });
  }
  for (const negocio of NEGOCIOS) {
    await insertarLugar(db, 'NEGOCIO', negocio, { esDemo: true, fuente: FUENTE_NEGOCIO });
    if (negocio.responsable) {
      await db.query(
        `INSERT INTO negocio_responsables (lugar_id, usuario_id)
         SELECT l.id, u.id FROM lugares l, usuarios u
          WHERE l.slug = $1 AND lower(u.correo) = lower($2)
         ON CONFLICT DO NOTHING`,
        [negocio.slug, negocio.responsable],
      );
    }
  }
}

module.exports = { sembrar, ATRACTIVOS, NEGOCIOS };
