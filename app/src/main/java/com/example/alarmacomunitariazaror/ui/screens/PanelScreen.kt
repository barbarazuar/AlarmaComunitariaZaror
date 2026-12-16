package com.example.alarmacomunitariazaror.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.alarmacomunitariazaror.R
import com.example.alarmacomunitariazaror.model.ClimaUiState
import com.example.alarmacomunitariazaror.model.PanelUiState
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.TipoEmergencia
import com.example.alarmacomunitariazaror.ui.components.CampoValidado
import com.example.alarmacomunitariazaror.ui.components.ClimaCard
import com.example.alarmacomunitariazaror.ui.components.SelectorTipoEmergencia

@Composable
fun PanelScreen(
    panel: PanelUiState,                          // todo lo que la pantalla muestra
    clima: ClimaUiState,                          // dato de la API externa (clima del sector)
    nombreVecino: String,                         // datos del vecino con sesión iniciada
    rolUsuario: RolUsuario = RolUsuario.VECINO,
    onTipoChange: (TipoEmergencia) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onTomarFoto: () -> Unit,                      // la acción real (cámara) la decide PanelRoute
    onPedirUbicacion: () -> Unit,
    onActivar: () -> Unit,
    onDesactivar: () -> Unit
) {
    // ----- ANIMACIÓN 1: pulso infinito del botón mientras la alarma está activa -----
    val transicion = rememberInfiniteTransition(label = "pulso")
    val escalaPulso by transicion.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,                                  // crece un 8 %
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600),          // 0,6 s de ida
            repeatMode = RepeatMode.Reverse                   // y vuelve
        ),
        label = "escala"
    )
    val escala = if (panel.alarmaActiva) escalaPulso else 1f  // sin alarma: tamaño normal

    // ----- ANIMACIÓN 2: el color cambia suavemente al activar/detener -----
    val colorBoton by animateColorAsState(
        targetValue = if (panel.alarmaActiva) Color(0xFF7F0000) else Color(0xFFD32F2F),
        animationSpec = tween(500),
        label = "colorBoton"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- Tarjeta con los datos del vecino y logo institucional ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(46.dp),
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_zaror),
                        contentDescription = "Logo Zaror",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(nombreVecino, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Sector Población Zaror, Cerrillos", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(6.dp))
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Rol: ${rolUsuario.etiqueta}") }
                    )
                }
            }
        }

        if (rolUsuario.esSoloLectura()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Visibility, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = rolUsuario.resumenPrivilegios(),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        ClimaCard(clima)

        // --- ANIMACIÓN 3: aviso verde que aparece y desaparece ---
        AnimatedVisibility(
            visible = panel.mensajeExito,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (panel.enviadaAlServidor) "Alerta enviada al servidor"
                        else "Guardada en este dispositivo (se enviará cuando haya conexión)",
                        color = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(visible = panel.mensajeError != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = panel.mensajeError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // --- Formulario de la alerta (con validación por campo) ---
        SelectorTipoEmergencia(panel.tipo, onTipoChange, panel.errores.tipo)
        CampoValidado(
            valor = panel.descripcion,
            onCambio = onDescripcionChange,
            etiqueta = "¿Qué está ocurriendo?",
            icono = Icons.Filled.Edit,
            error = panel.errores.descripcion,
            accion = ImeAction.Done
        )

        // --- Botones de recursos nativos (opcionales) ---
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPedirUbicacion, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Ubicación")
            }
            OutlinedButton(onClick = onTomarFoto, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Foto")
            }
        }
        Text("Ubicación: ${panel.ubicacion}", style = MaterialTheme.typography.bodySmall)

        // Vista previa de la foto (solo aparece si hay una)
        AnimatedVisibility(visible = panel.fotoUri != null) {
            AsyncImage(
                model = panel.fotoUri,
                contentDescription = "Foto adjunta a la alerta",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        Spacer(Modifier.height(8.dp))

        // --- BOTÓN DE PÁNICO CON ESTADO DE CARGA Y PULSO ---
        Button(
            // Si la alarma suena, el botón la detiene; si no, intenta activarla (bloqueado para rol Observador)
            onClick = if (panel.alarmaActiva) onDesactivar else onActivar,
            colors = ButtonDefaults.buttonColors(containerColor = colorBoton, contentColor = Color.White),
            enabled = !panel.guardando && (panel.alarmaActiva || rolUsuario.puedeActivarAlarmas),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.size(200.dp).scale(escala)   // scale aplica el pulso
        ) {
            if (panel.guardando) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "GUARDANDO…",
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = when {
                        !rolUsuario.puedeActivarAlarmas && !panel.alarmaActiva -> "SOLO\nLECTURA"
                        panel.alarmaActiva -> "DETENER\nALARMA"
                        else -> "ACTIVAR\nALARMA"
                    },
                    textAlign = TextAlign.Center,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = when {
                panel.alarmaActiva -> "La alarma está sonando…"
                !rolUsuario.puedeActivarAlarmas -> "Tu rol de Observador no permite activar alarmas"
                else -> "Completa los datos y pulsa el botón"
            },
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Demostración académica: no reemplaza servicios formales de emergencia.",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}
