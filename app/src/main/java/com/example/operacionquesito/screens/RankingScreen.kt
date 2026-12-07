package com.example.operacionquesito.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// Modelo de datos de un jugador (nombre y puntuación, como se muestra en la app)
data class Jugador(
    val nombre: String,
    val puntuacion: Int
)

// Nodo "puntuaciones" de la Realtime Database de Firebase, la misma donde guarda Unity
private const val RANKING_URL =
    "https://operacion-quesito-default-rtdb.firebaseio.com/puntuaciones.json"

// Descarga el ranking por la API REST de Firebase (lectura pública según las reglas)
private suspend fun descargarRanking(): List<Jugador> = withContext(Dispatchers.IO) {
    val conexion = URL(RANKING_URL).openConnection() as HttpURLConnection
    try {
        conexion.requestMethod = "GET"
        conexion.connectTimeout = 8000
        conexion.readTimeout = 8000

        if (conexion.responseCode != HttpURLConnection.HTTP_OK) {
            throw Exception("Respuesta HTTP ${conexion.responseCode}")
        }

        val texto = conexion.inputStream.bufferedReader().use { it.readText() }
        if (texto.isBlank() || texto == "null") {
            return@withContext emptyList<Jugador>()
        }

        val json = JSONObject(texto)
        val lista = mutableListOf<Jugador>()
        val claves = json.keys()
        while (claves.hasNext()) {
            val registro = json.optJSONObject(claves.next()) ?: continue
            lista.add(
                Jugador(
                    nombre = registro.optString("nombre", "Jugador"),
                    puntuacion = registro.optInt("totalCoin", 0)
                )
            )
        }
        lista.sortedByDescending { it.puntuacion }.take(50)
    } finally {
        conexion.disconnect()
    }
}

@Composable
fun RankingScreen(
    onVolverClick: () -> Unit
) {
    val fondo = Color(0xFFFFF8E7)
    val cafe = Color(0xFF5D4037)
    val naranja = Color(0xFFFFA726)

    var jugadores by remember { mutableStateOf<List<Jugador>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var recarga by remember { mutableIntStateOf(0) }

    // Descarga el ranking al abrir la pantalla y lo actualiza cada 15 segundos.
    // Al presionar "Actualizar" cambia "recarga" y el ciclo vuelve a empezar de inmediato.
    LaunchedEffect(recarga) {
        while (true) {
            try {
                jugadores = descargarRanking()
                error = null
            } catch (e: Exception) {
                if (jugadores.isEmpty()) {
                    error = "No se pudo cargar el ranking. Revisa tu conexión a internet."
                }
            }
            cargando = false
            delay(15_000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .safeDrawingPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = "🏆 Ranking de jugadores",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            color = cafe,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "¡Los mejores recolectores de quesitos!",
            fontSize = 16.sp,
            color = cafe,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                cargando && jugadores.isEmpty() -> {
                    CircularProgressIndicator(color = naranja)
                }

                error != null -> {
                    Text(
                        text = error ?: "",
                        fontSize = 16.sp,
                        color = cafe,
                        textAlign = TextAlign.Center
                    )
                }

                jugadores.isEmpty() -> {
                    Text(
                        text = "Aún no hay partidas registradas.\n¡Sé el primero en jugar!",
                        fontSize = 16.sp,
                        color = cafe,
                        textAlign = TextAlign.Center
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(jugadores) { index, jugador ->

                            val posicion = index + 1

                            val medalla = when (posicion) {
                                1 -> "🥇"
                                2 -> "🥈"
                                3 -> "🥉"
                                else -> "$posicion."
                            }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                ),
                                elevation = CardDefaults.cardElevation(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {

                                    Text(
                                        text = medalla,
                                        fontSize = 26.sp,
                                        modifier = Modifier.width(52.dp)
                                    )

                                    Text(
                                        text = jugador.nombre,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cafe,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        text = "${jugador.puntuacion} pts",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = naranja
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = {
                cargando = true
                recarga++
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("🔄 Actualizar", color = cafe)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onVolverClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = naranja
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("← Volver al inicio")
        }
    }
}
