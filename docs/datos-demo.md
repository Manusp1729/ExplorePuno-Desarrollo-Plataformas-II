# Datos demo del catálogo (I2)

Se cargan con `npm run db:seed` (archivo `backend/db/seeds/002_lugares_negocios.js`). Volver a correrlo no duplica nada: cada lugar se identifica por su `slug`, y un lugar que ya existe no se toca, así no se pierde lo que el administrador editó.

## Atractivos reales (10)

Son lugares que existen. Por eso van con `es_demo = false`. Las descripciones y recomendaciones las escribió el grupo. Los horarios dicen "(referencial)" cuando no se confirmaron en una fuente oficial.

**Coordenadas: falta comprobarlas.** Se escribieron sin poder abrir OpenStreetMap desde el entorno local de pruebas. Antes de la demo, Manuel abre cada enlace y revisa que el marcador caiga sobre el lugar. Si no cae, corrige el punto con `PATCH /admin/lugares/{id}` en Swagger (`latitud` y `longitud`) y también en el archivo de datos demo. Después marca la casilla.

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

**Imágenes.** Los 10 atractivos tienen foto de Wikimedia Commons con licencia libre (CC BY, CC BY-SA o CC0). El crédito (autor y licencia) se guarda en `imagenes_lugar.credito` y la ficha lo muestra debajo de cada foto, como piden esas licencias. Se eligieron fotos sin personas reconocibles. Los 4 negocios son ficticios (`es_demo`), así que no existe una foto real de ellos: muestran la ilustración de su categoría a propósito. Si una foto no carga (sin red), también se ve la ilustración.

**Revisión del 22/12/2026.** Se comprobó cada archivo con la API de Commons: existe, su licencia permite el uso con crédito y su descripción y categorías corresponden al lugar asignado (no se juzgó solo por el nombre del archivo). Las 14 URL responden. El mirador Kuntur Wasi, que antes mostraba la ilustración, ahora tiene 3 fotos reales del «Registro fotográfico de Puno, noviembre 2023» de Wikimedia Perú.

| Lugar | Archivo en Commons | Autor y licencia |
|---|---|---|
| Islas flotantes de los Uros | [Uros3.jpg](https://commons.wikimedia.org/wiki/File:Uros3.jpg) | Cmunozjugo, CC BY-SA 3.0 |
| Islas flotantes de los Uros | [Uros-floating-islands-puno-peru-aerial.jpg](https://commons.wikimedia.org/wiki/File:Uros-floating-islands-puno-peru-aerial.jpg) | Gentle, CC BY-SA 4.0 |
| Isla Taquile | [Peru_Isla_Taquile.jpg](https://commons.wikimedia.org/wiki/File:Peru_Isla_Taquile.jpg) | Unukorno, CC BY 3.0 |
| Isla Taquile | [Taquile_from_Amantani.jpg](https://commons.wikimedia.org/wiki/File:Taquile_from_Amantani.jpg) | Ingo Mehling, CC BY-SA 4.0 |
| Isla Amantaní | [Atardecer_en_el_Apu_Pachatata,_2023.jpg](https://commons.wikimedia.org/wiki/File:Atardecer_en_el_Apu_Pachatata%2C_2023.jpg) | Abelchristian111, CC BY 4.0 |
| Sillustani | [05_Sillustani_Peru_3399_(14955981029).jpg](https://commons.wikimedia.org/wiki/File:05_Sillustani_Peru_3399_(14955981029).jpg) | bobistraveling, CC BY 2.0 |
| Cutimbo | [Chullpas_of_Cutimbo_in_Peru.jpg](https://commons.wikimedia.org/wiki/File:Chullpas_of_Cutimbo_in_Peru.jpg) | BrunoLocatelli, CC BY-SA 4.0 |
| Catedral de Puno | [Basílica_Catedral_de_Puno_01.jpg](https://commons.wikimedia.org/wiki/File:Bas%C3%ADlica_Catedral_de_Puno_01.jpg) | Omar Vega Ramos, CC BY-SA 4.0 |
| Arco Deustua | [Arco_Deustua_Puno.jpg](https://commons.wikimedia.org/wiki/File:Arco_Deustua_Puno.jpg) | Jordan Israel, CC BY-SA 4.0 |
| Museo Carlos Dreyer | [Museo_Carlos_Dreyer_en_Puno_01.jpg](https://commons.wikimedia.org/wiki/File:Museo_Carlos_Dreyer_en_Puno_01.jpg) | Omar Vega Ramos, CC BY-SA 4.0 |
| Mirador Kuntur Wasi | [Mirador_Kuntur_Wasi,_Puno_05.jpg](https://commons.wikimedia.org/wiki/File:Mirador_Kuntur_Wasi,_Puno_05.jpg) | Ordzonhyd Rudyard Tarco Palomino, CC BY 4.0 |
| Mirador Kuntur Wasi | [Mirador_Kuntur_Wasi,_Puno_04.jpg](https://commons.wikimedia.org/wiki/File:Mirador_Kuntur_Wasi,_Puno_04.jpg) | Ordzonhyd Rudyard Tarco Palomino, CC BY 4.0 |
| Mirador Kuntur Wasi | [Mirador_Kuntur_Wasi,_Puno_09.jpg](https://commons.wikimedia.org/wiki/File:Mirador_Kuntur_Wasi,_Puno_09.jpg) | Ordzonhyd Rudyard Tarco Palomino, CC BY 4.0 |
| Buque Yavari | [Ship_MN_Yavari_1862,_in_Lake_Titicaca,_Puno,_Peru,_2010_a.jpg](https://commons.wikimedia.org/wiki/File:Ship_MN_Yavari_1862%2C_in_Lake_Titicaca%2C_Puno%2C_Peru%2C_2010_a.jpg) | Nils Öberg, CC0 |

Para cambiar o agregar fotos se usa `PATCH /admin/lugares/{id}` con `imagenes: [{ url, descripcion, credito }]`. La `descripcion` la lee el lector de pantalla (RNF-02). La app se identifica ante Wikimedia con su propio User-Agent (`ExplorePunoApp`), porque Commons rechaza las descargas anónimas de `okhttp`.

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
