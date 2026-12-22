# Datos demo del catálogo (I2)

Se cargan con `npm run db:seed` (archivo `backend/db/seeds/002_lugares_negocios.js`). Volver a correrlo no duplica nada: cada lugar se identifica por su `slug`, y un lugar que ya existe no se toca, así no se pierde lo que el administrador editó.

## Atractivos reales (10)

Son lugares que existen. Por eso van con `es_demo = false`. Las descripciones y recomendaciones las escribió el grupo. Los horarios dicen "(referencial)" cuando no se confirmaron en una fuente oficial.

**Coordenadas: falta comprobarlas.** Se escribieron sin poder abrir OpenStreetMap desde el entorno de Claude. Antes de la demo, Manuel abre cada enlace y revisa que el marcador caiga sobre el lugar. Si no cae, corrige el punto con `PATCH /admin/lugares/{id}` en Swagger (`latitud` y `longitud`) y también en el archivo de datos demo. Después marca la casilla.

| Lugar | Categoría | Latitud, longitud | Comprobar | Revisado |
|---|---|---|---|---|
| Islas flotantes de los Uros | naturaleza-y-lago | -15.8189, -69.9689 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.8189&mlon=-69.9689#map=16/-15.8189/-69.9689) | ☐ |
| Isla Taquile | turismo-vivencial | -15.77, -69.685 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.77&mlon=-69.685#map=16/-15.77/-69.685) | ☐ |
| Isla Amantaní | turismo-vivencial | -15.66, -69.71 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.66&mlon=-69.71#map=16/-15.66/-69.71) | ☐ |
| Complejo arqueológico de Sillustani | arqueologia | -15.7208, -70.1578 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.7208&mlon=-70.1578#map=16/-15.7208/-70.1578) | ☐ |
| Complejo arqueológico de Cutimbo | arqueologia | -15.96, -70.076 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.96&mlon=-70.076#map=16/-15.96/-70.076) | ☐ |
| Catedral Basílica San Carlos Borromeo | iglesias-y-arquitectura | -15.8403, -70.0283 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.8403&mlon=-70.0283#map=16/-15.8403/-70.0283) | ☐ |
| Arco Deustua | iglesias-y-arquitectura | -15.838, -70.029 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.838&mlon=-70.029#map=16/-15.838/-70.029) | ☐ |
| Museo Municipal Carlos Dreyer | museos-y-cultura | -15.8409, -70.0278 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.8409&mlon=-70.0278#map=16/-15.8409/-70.0278) | ☐ |
| Buque museo Yavari | museos-y-cultura | -15.8236, -70.0048 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.8236&mlon=-70.0048#map=16/-15.8236/-70.0048) | ☐ |
| Mirador Kuntur Wasi | miradores | -15.835, -70.034 | [ver en OSM](https://www.openstreetmap.org/?mlat=-15.835&mlon=-70.034#map=16/-15.835/-70.034) | ☐ |

Las coordenadas de Cutimbo, Taquile y Amantaní son las menos seguras. En las islas basta con que el punto caiga sobre la isla.

**Imágenes:** cada atractivo se carga con una foto de Wikimedia Commons (`backend/db/seeds/005_fotos_lugares.js`, de I3; autores en [créditos](licencias/creditos.md)). Solo se agrega si el lugar no tiene ninguna. Para poner otra se usa `PATCH /admin/lugares/{id}` con `imagenes: [{ url, descripcion, credito }]`. Conviene que sea una foto de Wikimedia Commons con licencia libre, y en `credito` va el autor y la licencia. La `descripcion` la lee el lector de pantalla (RNF-02).

## Negocios ficticios (5)

Son inventados para la demostración. Llevan `es_demo = true`, "(demo)" en el nombre, una dirección ficticia y un teléfono `+51 951 000 00X` que no existe. Sus webs apuntan a `example.com`. La Ficha y Mis negocios los marcan como "Dato de muestra".

| Negocio | Categoría | Estado | Responsable |
|---|---|---|---|
| Restaurante La Totora (demo) | restaurante | PUBLICADO | responsable@explorepuno.pe |
| Hostal Lago Azul (demo) | hospedaje | PUBLICADO | — |
| Lanchas Titicaca (demo) | transporte | PUBLICADO | — |
| Guías del Altiplano (demo) | servicio-turistico | PUBLICADO | — |
| Café El Mirador (demo, oculto) | restaurante | OCULTO | — |

El café oculto sirve para probar que lo `OCULTO` no aparece en Explorar ni en la Ficha (CA-01).

## Campo `fuente`

Cada lugar guarda de dónde salió su dato:

- Atractivos: "Texto del Grupo 9; coordenadas por comprobar en OpenStreetMap". Cuando Manuel compruebe las coordenadas, puede cambiarla por "Coordenadas comprobadas en OpenStreetMap el 21/12/2026".
- Negocios: "Negocio ficticio creado para la demostración".
