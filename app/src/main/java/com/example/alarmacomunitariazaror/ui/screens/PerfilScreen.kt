package com.example.alarmacomunitariazaror.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.alarmacomunitariazaror.ui.components.CampoValidado
import com.example.alarmacomunitariazaror.util.ValidadorFormulario

/**
 * Pantalla de visualización y modificación de perfil del usuario conectado.
 * Usa State Hoisting para recibir los datos de sesión y notificar los cambios validados.
 */
@Composable
fun PerfilScreen(
    nombreInicial: String,
    correo: String,
    direccionInicial: String,
    rol: String = "VECINO",
    cargando: Boolean = false,
    mensajeExito: String? = null,
    mensajeError: String? = null,
    onGuardar: (nombre: String, direccion: String) -> Unit
) {
    var nombre by rememberSaveable(nombreInicial) { mutableStateOf(nombreInicial) }
    var direccion by rememberSaveable(direccionInicial) { mutableStateOf(direccionInicial) }
    var intentoEnvio by rememberSaveable { mutableStateOf(false) }

    val errorNombre = if (intentoEnvio || nombre != nombreInicial) ValidadorFormulario.nombre(nombre) else null
    val errorDireccion = if (intentoEnvio || direccion != direccionInicial) ValidadorFormulario.direccion(direccion) else null
    val sinCambios = nombre.trim() == nombreInicial.trim() && direccion.trim() == direccionInicial.trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tarjeta resumen con el correo identificador y el rol asignado
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(correo.ifBlank { "vecino@zaror.cl" }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                }
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = { Text("Rol: $rol") },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        AnimatedVisibility(
            visible = mensajeExito != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(mensajeExito.orEmpty(), color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }

        AnimatedVisibility(visible = mensajeError != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
                    Text(mensajeError.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }

        Text("Editar mis datos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        CampoValidado(
            valor = nombre,
            onCambio = { nombre = it },
            etiqueta = "Nombre completo",
            icono = Icons.Filled.Person,
            error = errorNombre
        )

        CampoValidado(
            valor = direccion,
            onCambio = { direccion = it },
            etiqueta = "Dirección",
            icono = Icons.Filled.Home,
            error = errorDireccion,
            accion = ImeAction.Done
        )

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = {
                intentoEnvio = true
                if (ValidadorFormulario.nombre(nombre) == null && ValidadorFormulario.direccion(direccion) == null) {
                    onGuardar(nombre.trim(), direccion.trim())
                }
            },
            enabled = !cargando && !sinCambios,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Guardar cambios")
            }
        }
    }
}
