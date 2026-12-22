# Informe · Mapa e itinerarios por dentro (I3)

Responsable: Jhonatan Parillo Umiña (I3). Describe cómo está hecho lo que se ve en [Diseño de pantallas](../diseno-pantallas/diseno-mapa-e-itinerarios.md).

## 1. Servicio de mapas

| Tema | Decisión |
|---|---|
| Datos y teselas | OpenStreetMap, servidor `tile.openstreetmap.org` |
| Biblioteca | osmdroid 6.1.20. No necesita clave, cuenta ni pago |
| Crédito | «© OpenStreetMap» siempre visible; al tocarlo abre la página de derechos de autor |
| Identificación | La app envía su nombre y versión como `User-Agent`, como pide la [política de uso](https://operations.osmfoundation.org/policies/tiles/) |
| Caché | Las teselas vistas se guardan en la caché de la app |
| Límite | El servidor es gratuito y no garantiza disponibilidad. Alcanza para el curso; una app publicada debería usar un proveedor con contrato |
| Posición | `LocationManager` de Android: no depende de Google Play Services |

**Sin GPS (emulador):** en Extended controls, Location, se fija un punto, por ejemplo `-15.8402, -70.0219`.

## 2. Cómo fluye la información

```mermaid
flowchart LR
  MS[MapScreen] --> MV[MapViewModel] --> CR[CatalogRepository] --> L["GET /lugares"]
  MV --> LP[LocationProvider: GPS]
  TS[TripsScreen y TripDetailScreen] --> TV[TripsViewModel y TripDetailViewModel] --> TR[TripRepository] --> I["/itinerarios"]
  AS[AddToTripSheet] --> AV[AddToTripViewModel] --> TR
  MS --> AS
  FI[Ficha del lugar] --> AS
```

La posición llega a `MapViewModel` y ahí se queda: ninguna ruta de la API la recibe.

## 3. Archivos

Dentro de `app/app/src/main/java/pe/edu/unap/explorepuno/`:

| Archivo | Qué hace |
|---|---|
| `feature/mapa/MapViewModel.kt` | Lugares, filtro, permiso, posición, distancias, vista guardada y lugar pedido por la ficha |
| `feature/mapa/MapScreen.kt` | Pantalla: filtros, avisos, botones, tarjeta y lista |
| `feature/mapa/OsmMap.kt` | El mapa de osmdroid dentro de Compose |
| `feature/mapa/MapMarkers.kt` | Dibuja los marcadores y agrupa los que se enciman |
| `feature/itinerarios/TripAgenda.kt` | Reglas de la agenda: meses, textos de fecha, resumen y distancia entre paradas |
| `feature/itinerarios/TripsScreen.kt` | Agenda (P-08) |
| `feature/itinerarios/TripDetailScreen.kt` | Detalle (P-09) |
| `feature/itinerarios/TripFormSheet.kt` | Formularios de itinerario y de nota |
| `feature/itinerarios/AddToTripSheet.kt` | Agregar a un itinerario (P-10) |
| `core/designsystem/travel/` | Letra, formas, íconos por categoría, fotos y mensajes de estas pantallas |

## 4. Rutas del servidor

Contrato completo en `backend/docs/openapi.yaml`. Todas piden sesión y solo ven los itinerarios de esa persona.

| Ruta | Uso en la app |
|---|---|
| `GET /itinerarios` | Agenda. Cada uno trae `totalParadas`, `totalVisitadas` y `portada` (primera foto del recorrido) |
| `POST /itinerarios` | Crear, con `notas` opcionales |
| `GET /itinerarios/{id}` | Detalle con sus paradas |
| `PATCH /itinerarios/{id}` | Nombre, fecha y notas. Unas notas vacías las borran |
| `DELETE /itinerarios/{id}` | Eliminar |
| `POST /itinerarios/{id}/paradas` | Agregar un lugar, con nota opcional |
| `PUT /itinerarios/{id}/orden` | Orden completo de las paradas |
| `PATCH /itinerarios/{id}/paradas/{paradaId}` | Visitado o nota. Una nota vacía la borra |
| `DELETE /itinerarios/{id}/paradas/{paradaId}` | Quitar |

## 5. Decisiones

- **Vista del mapa.** Se guarda en `SavedStateHandle`: sobrevive a cambiar de pestaña y a que Android cierre la app en segundo plano.
- **Ver ubicación.** La ruta `UbicacionLugar(lugarId)` abre la misma pantalla. El mapa empieza en ese lugar y no salta a la posición de la persona, aunque ya haya permiso.
- **Permiso bloqueado.** Android no avisa cuándo deja de mostrar el diálogo. La app lo deduce: si tras una negativa `shouldShowRequestPermissionRationale` es falso, ofrece Ajustes. Si la persona cierra el diálogo sin responder la primera vez, también puede ver esa opción; Ajustes le sirve igual.
- **Agrupar marcadores.** Se recalcula cada medio nivel de zoom, no en cada movimiento, para que el mapa siga fluido.
- **Deshacer.** El servidor no tiene una papelera. La app vuelve a agregar el lugar con su nota y luego restaura el orden y la marca de visitado. Si algo falla a medias, muestra lo que quedó en el servidor.
- **Distancias.** Son en línea recta (Haversine) y la app lo dice. No hay cálculo de rutas.
- **Fotos.** Son las del catálogo; sus autores están en [`datos-demo.md`](../datos-demo.md). Sin foto o sin red se ve la ilustración de la categoría.

## 6. Límites conocidos

- El mapa y los itinerarios necesitan red; no se guardan para usarlos sin conexión.
- La nota se escribe después de agregar el lugar, no al agregarlo.
- Falta una revisión con TalkBack en un celular.
