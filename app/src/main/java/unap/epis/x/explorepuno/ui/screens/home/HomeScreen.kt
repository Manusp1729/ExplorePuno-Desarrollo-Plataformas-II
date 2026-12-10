package unap.epis.x.explorepuno.ui.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import unap.epis.x.explorepuno.ui.theme.ExplorePunoTheme

// Colores de esta primera pantalla (después pueden pasarse a ui/theme/Color.kt).
private val VerdeOscuro = Color(0xFF153C43)
private val VerdePuno = Color(0xFF167E78)
private val VerdeSuave = Color(0xFFE6F2EE)
private val Fondo = Color(0xFFF7F9F7)
private val GrisTexto = Color(0xFF667780)
private val Dorado = Color(0xFFF0BC70)

// DATOS DE DEMOSTRACIÓN: se reemplazarán por la API REST del equipo.
private data class LugarDemo(
    val nombre: String,
    val ubicacion: String,
    val categoria: String,
    val etiqueta: String,
    val paisaje: Int
)

private val lugaresDemo = listOf(
    LugarDemo("Islas de los Uros", "Lago Titicaca", "Atractivos", "Cultura viva", 0),
    LugarDemo("Sillustani", "Atuncolla, Puno", "Atractivos", "Historia", 1),
    LugarDemo("Isla Taquile", "Lago Titicaca", "Atractivos", "Tradición", 2)
)

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    var busqueda by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Todos") }
    val estadoLista = rememberLazyListState()
    val estadoMensaje = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val teclado = LocalSoftwareKeyboardController.current

    fun avisar(seccion: String) {
        scope.launch {
            estadoMensaje.showSnackbar("$seccion se conectará cuando integremos ese módulo.")
        }
    }

    fun irALugares() {
        teclado?.hide()
        scope.launch { estadoLista.animateScrollToItem(4) }
    }

    val resultados = lugaresDemo.filter { lugar ->
        (categoria == "Todos" || lugar.categoria == categoria) &&
                (busqueda.isBlank() ||
                        lugar.nombre.contains(busqueda, ignoreCase = true) ||
                        lugar.ubicacion.contains(busqueda, ignoreCase = true) ||
                        lugar.etiqueta.contains(busqueda, ignoreCase = true))
    }

    Scaffold(
        modifier = modifier,
        containerColor = Fondo,
        snackbarHost = { SnackbarHost(estadoMensaje) },
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 4.dp
            ) {
                val opciones = listOf(
                    Triple("Inicio", "⌂", "Inicio"),
                    Triple("Explorar", "⌕", "Explorar"),
                    Triple("Mapa", "⌖", "Mapa"),
                    Triple("Favoritos", "♡", "Favoritos"),
                    Triple("Perfil", "◉", "Perfil")
                )
                opciones.forEach { (titulo, simbolo, destino) ->
                    NavigationBarItem(
                        selected = destino == "Inicio",
                        onClick = {
                            when (destino) {
                                "Inicio" -> scope.launch { estadoLista.animateScrollToItem(0) }
                                "Explorar" -> irALugares()
                                else -> avisar(destino)
                            }
                        },
                        icon = { Text(simbolo, fontSize = 23.sp) },
                        label = { Text(titulo, fontSize = 10.sp, maxLines = 1) },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = VerdePuno,
                            selectedTextColor = VerdeOscuro,
                            indicatorColor = VerdeSuave,
                            unselectedIconColor = GrisTexto,
                            unselectedTextColor = GrisTexto
                        )
                    )
                }
            }
        }
    ) { paddingPantalla ->
        LazyColumn(
            state = estadoLista,
            modifier = Modifier.fillMaxSize().padding(paddingPantalla),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                Encabezado(onPerfil = { avisar("Perfil e inicio de sesión") })
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TU GUÍA DEL ALTIPLANO", color = VerdePuno, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Text("Puno empieza\ncontigo.", color = VerdeOscuro, fontSize = 36.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold)
                    Text("Explora culturas, paisajes y experiencias únicas a tu manera.", color = GrisTexto, fontSize = 14.sp, lineHeight = 21.sp)
                }
            }
            item {
                BannerPrincipal(onExplorar = {
                    categoria = "Todos"
                    irALugares()
                })
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Busca un lugar en Puno...", color = GrisTexto, fontSize = 14.sp) },
                        leadingIcon = { Text("⌕", color = VerdePuno, fontSize = 27.sp) },
                        trailingIcon = {
                            if (busqueda.isNotEmpty()) {
                                Text(
                                    "✕",
                                    modifier = Modifier.clickable { busqueda = "" }.padding(10.dp),
                                    color = GrisTexto
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { irALugares() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = VerdePuno,
                            unfocusedBorderColor = Color(0xFFE5EAE7)
                        )
                    )
                    Text("¿Qué quieres descubrir?", color = VerdeOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        AccesoRapido("⛰", "Atractivos", categoria == "Atractivos", Modifier.weight(1f)) {
                            categoria = "Atractivos"
                            irALugares()
                        }
                        AccesoRapido("▣", "Negocios", categoria == "Negocios", Modifier.weight(1f)) {
                            categoria = "Negocios"
                            irALugares()
                        }
                        AccesoRapido("⌖", "Mapa", false, Modifier.weight(1f)) { avisar("Mapa y GPS") }
                        AccesoRapido("♡", "Favoritos", false, Modifier.weight(1f)) { avisar("Favoritos") }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lugares para explorar", color = VerdeOscuro, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Selección de ejemplo · datos de demostración", color = GrisTexto, fontSize = 11.sp)
                        }
                        Text(
                            "Ver todos",
                            color = VerdePuno,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                busqueda = ""
                                categoria = "Todos"
                            }.padding(6.dp)
                        )
                    }
                    if (resultados.isEmpty()) {
                        Surface(shape = RoundedCornerShape(20.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Aún no hay resultados", fontWeight = FontWeight.Bold, color = VerdeOscuro)
                                Text(
                                    if (categoria == "Negocios") "El catálogo de negocios aparecerá al conectar la API de Gabo."
                                    else "Prueba con otro nombre o elimina el filtro.",
                                    color = GrisTexto, fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(resultados) { lugar ->
                                TarjetaLugar(lugar) { avisar("La ficha de ${lugar.nombre}") }
                            }
                        }
                    }
                }
            }
            item {
                PanelItinerario(onClick = { avisar("Itinerarios de Jhonatan") })
            }
            item {
                Text(
                    "Versión inicial de ExplorePuno · Los lugares mostrados son datos de demostración.",
                    color = GrisTexto,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun Encabezado(onPerfil: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(VerdeOscuro, VerdePuno))),
            contentAlignment = Alignment.Center
        ) {
            Text("EP", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("ExplorePuno", color = VerdeOscuro, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Text("Descubre el altiplano", color = GrisTexto, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onPerfil),
            contentAlignment = Alignment.Center
        ) {
            Text("◉", fontSize = 25.sp, color = VerdeOscuro)
        }
    }
}

@Composable
private fun BannerPrincipal(onExplorar: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(218.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF123B4A), Color(0xFF177B7C))))
    ) {
        PaisajePuno(modifier = Modifier.fillMaxSize(), variante = 3)
        Column(
            modifier = Modifier.fillMaxHeight().padding(19.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(color = Color.White.copy(alpha = 0.17f), shape = RoundedCornerShape(50)) {
                Text("EXPERIENCIAS EN PUNO", color = Color.White, fontSize = 9.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Cada rincón tiene\nuna historia.", color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = 24.sp, lineHeight = 28.sp)
                Button(
                    onClick = onExplorar,
                    colors = ButtonDefaults.buttonColors(containerColor = Dorado, contentColor = VerdeOscuro),
                    contentPadding = PaddingValues(horizontal = 17.dp, vertical = 9.dp),
                    shape = RoundedCornerShape(13.dp)
                ) { Text("Explorar lugares  →", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun AccesoRapido(
    simbolo: String,
    titulo: String,
    seleccionado: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(17.dp))
            .background(if (seleccionado) VerdeSuave else Color.White)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(simbolo, fontSize = 24.sp, color = VerdePuno)
        Text(titulo, fontSize = 10.sp, color = VerdeOscuro,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun TarjetaLugar(lugar: LugarDemo, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(234.dp).clip(RoundedCornerShape(22.dp))
            .background(Color.White).clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(128.dp)) {
            PaisajePuno(Modifier.fillMaxSize(), lugar.paisaje)
            Surface(
                color = Color.White.copy(alpha = 0.92f),
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(11.dp)
            ) {
                Text(lugar.etiqueta, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = VerdeOscuro, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(lugar.nombre, color = VerdeOscuro, fontSize = 16.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("⌖  ${lugar.ubicacion}", color = GrisTexto, fontSize = 12.sp, maxLines = 1)
            Text("Conocer más  →", color = VerdePuno, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PanelItinerario(onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(VerdeSuave).clickable(onClick = onClick).padding(17.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(51.dp).clip(RoundedCornerShape(15.dp)).background(Color.White),
            contentAlignment = Alignment.Center
        ) { Text("↝", fontSize = 30.sp, color = VerdePuno) }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Tu viaje, a tu ritmo", color = VerdeOscuro, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Organiza tus visitas con un itinerario personalizado.", color = GrisTexto,
                fontSize = 12.sp, lineHeight = 17.sp)
            Text("Planificar recorrido  →", color = VerdePuno, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// Ilustración original creada con Canvas: no requiere fotos ni librerías externas.
@Composable
private fun PaisajePuno(modifier: Modifier = Modifier, variante: Int = 0) {
    val cielo = when (variante) {
        1 -> listOf(Color(0xFFB1C5C5), Color(0xFFEAD8B9))
        2 -> listOf(Color(0xFF6DABB1), Color(0xFFD6DDD0))
        3 -> listOf(Color(0xFF1D6377), Color(0xFF2A8A8B))
        else -> listOf(Color(0xFF79B2C1), Color(0xFFD5DFD0))
    }
    Canvas(modifier = modifier.background(Brush.verticalGradient(cielo))) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = if (variante == 3) Color(0xFFF5C77A) else Color(0xFFFFE1A6),
            radius = h * 0.14f,
            center = Offset(w * 0.80f, h * 0.26f)
        )
        val montanasFondo = Path().apply {
            moveTo(0f, h * 0.80f)
            lineTo(w * 0.20f, h * 0.42f)
            lineTo(w * 0.34f, h * 0.65f)
            lineTo(w * 0.53f, h * 0.31f)
            lineTo(w * 0.76f, h * 0.68f)
            lineTo(w, h * 0.44f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(montanasFondo, if (variante == 3) Color(0xFF2F7A80) else Color(0xFF70969A))
        val montanasCerca = Path().apply {
            moveTo(0f, h * 0.88f)
            lineTo(w * 0.21f, h * 0.68f)
            lineTo(w * 0.37f, h * 0.83f)
            lineTo(w * 0.67f, h * 0.58f)
            lineTo(w, h * 0.81f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(montanasCerca, if (variante == 3) Color(0xFF1F6672) else Color(0xFF4C7B80))
        val lago = Path().apply {
            moveTo(0f, h * 0.89f)
            quadraticBezierTo(w * 0.50f, h * 0.82f, w, h * 0.91f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(lago, if (variante == 3) Color(0xFF164E64) else Color(0xFF3C8391))
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeScreenPreview() {
    ExplorePunoTheme { HomeScreen() }
}
