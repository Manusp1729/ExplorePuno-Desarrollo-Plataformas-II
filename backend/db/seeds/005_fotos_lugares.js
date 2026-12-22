// Fotografías reales de los atractivos, para las tarjetas del mapa y de los itinerarios (I3).
// Son de Wikimedia Commons y su licencia pide mostrar al autor: va en `credito`. La página de cada foto
// es https://commons.wikimedia.org/wiki/File:<archivo>.
// Se puede correr varias veces, y nunca toca un lugar que ya tenga fotos (por ejemplo, las del administrador).

const { createHash } = require('node:crypto');

const FOTOS = [
  {
    slug: 'islas-flotantes-de-los-uros',
    archivo: 'Islas_flotantes_de_los_Uros,_Lago_Titicaca,_Perú,_2015-08-01,_DD_25.JPG',
    descripcion: 'Islas flotantes de los Uros en el lago Titicaca',
    credito: 'Diego Delso, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'isla-taquile',
    archivo: '38_One_Tree_Isla_Taquile_Peru_3182_(14955111950).jpg',
    descripcion: 'Un árbol solitario frente al lago Titicaca en la isla Taquile',
    credito: 'bobistraveling, CC BY 2.0, Wikimedia Commons',
  },
  {
    slug: 'isla-amantani',
    archivo: 'Landscape_of_Amantaní_Island_from_Pachatata_temple.jpg',
    descripcion: 'Templo Pachatata y andenes de la isla Amantaní, con el lago al fondo',
    credito: 'H.dav.are, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'complejo-arqueologico-de-sillustani',
    archivo: 'Chullpas_de_Sillustani_3_-_PUN105_-_07062010.jpg',
    descripcion: 'Chullpas de Sillustani junto al humedal de Umayo',
    credito: 'FotosATP-Pe, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'complejo-arqueologico-de-cutimbo',
    archivo: 'Cutimbo_funeral_towers.jpg',
    descripcion: 'Torres funerarias de Cutimbo',
    credito: 'Migueltitikaka, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'catedral-de-puno',
    archivo: 'Catedral,_Puno,_Perú,_2015-08-01,_DD_49.JPG',
    descripcion: 'Catedral de Puno',
    credito: 'Diego Delso, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'arco-deustua',
    archivo: 'Arco_Deustua.jpg',
    descripcion: 'Arco Deustua, de piedra labrada, en la ciudad de Puno',
    credito: 'Yoshua29.ydsr, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'museo-carlos-dreyer',
    archivo: 'Museo_Carlos_Dreyer_en_Puno_02.jpg',
    descripcion: 'Fachada del Museo Municipal Carlos Dreyer',
    credito: 'Omar Vega Ramos, CC BY-SA 4.0, Wikimedia Commons',
  },
  {
    slug: 'buque-museo-yavari',
    archivo: 'Ship_MN_Yavari_1862,_in_Lake_Titicaca,_Puno,_Peru,_2010_a.jpg',
    descripcion: 'Buque Yavari, de 1862, en el lago Titicaca',
    credito: 'Nils Öberg, CC0 1.0, Wikimedia Commons',
  },
  {
    slug: 'mirador-kuntur-wasi',
    archivo: 'Mirador_Kuntur_Wasi,_Puno_01.jpg',
    descripcion: 'Mirador Kuntur Wasi de la ciudad de Puno',
    credito: 'Ordzonhyd Rudyard Tarco Palomino, CC BY 4.0, Wikimedia Commons',
  },
];

/** Dirección de la versión de 960 px. Wikimedia reparte los archivos en carpetas según el MD5 del nombre. */
function urlFoto(archivo) {
  const md5 = createHash('md5').update(archivo).digest('hex');
  const nombre = encodeURIComponent(archivo);
  return `https://upload.wikimedia.org/wikipedia/commons/thumb/${md5[0]}/${md5.slice(0, 2)}/${nombre}/960px-${nombre}`;
}

async function sembrar(db) {
  for (const foto of FOTOS) {
    await db.query(
      `INSERT INTO imagenes_lugar (lugar_id, url, descripcion, credito)
       SELECT l.id, $2, $3, $4 FROM lugares l
       WHERE l.slug = $1 AND NOT EXISTS (SELECT 1 FROM imagenes_lugar i WHERE i.lugar_id = l.id)`,
      [foto.slug, urlFoto(foto.archivo), foto.descripcion, foto.credito],
    );
  }
}

module.exports = { sembrar, FOTOS };
