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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.alarmacomunitariazaror.ui.components.CampoValidado
import com.example.alarmacomunitariazaror.util.ValidadorFormulario

/**
 * Pantalla de recuperación de contraseña.
 * Verifica la identidad del vecino mediante correo y dirección registrada (contrato POST /api/usuarios/recuperar-clave).
 */
@Composable
fun RecuperarClaveScreen(
    cargando: Boolean = false,
    mensajeExito: String? = null,
    mensajeError: String? = null,
    onRecuperar: (correo: String, direccion: String, nuevaClave: String) -> Unit,
    onVolver: () -> Unit
) {
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var nuevaClave by rememberSaveable { mutableStateOf("") }
    var confirmarClave by rememberSaveable { mutableStateOf("") }
    var intentoEnvio by rememberSaveable { mutableStateOf(false) }

    val errorCorreo = if (intentoEnvio) ValidadorFormulario.correo(correo) else null
    val errorDireccion = if (intentoEnvio) ValidadorFormulario.direccion(direccion) else null
    val errorClave = if (intentoEnvio) ValidadorFormulario.clave(nuevaClave) else null
    val errorConfirmar = if (intentoEnvio) ValidadorFormulario.confirmarClave(nuevaClave, confirmarClave) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.LockReset,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Text("Restablece tu contraseña", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Ingresa tu correo y la dirección con la que te registraste para verificar tu identidad.",
            style = MaterialTheme.typography.bodyMedium
        )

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

        CampoValidado(
            valor = correo,
            onCambio = { correo = it },
            etiqueta = "Correo electrónico",
            icono = Icons.Filled.Email,
            error = errorCorreo,
            tipoTeclado = KeyboardType.Email
        )

        CampoValidado(
            valor = direccion,
            onCambio = { direccion = it },
            etiqueta = "Dirección registrada (verificación)",
            icono = Icons.Filled.Home,
            error = errorDireccion
        )

        CampoValidado(
            valor = nuevaClave,
            onCambio = { nuevaClave = it },
            etiqueta = "Nueva contraseña",
            icono = Icons.Filled.Lock,
            error = errorClave,
            esClave = true
        )

        CampoValidado(
            valor = confirmarClave,
            onCambio = { confirmarClave = it },
            etiqueta = "Repetir nueva contraseña",
            icono = Icons.Filled.Lock,
            error = errorConfirmar,
            esClave = true,
            accion = ImeAction.Done
        )

        Spacer(Modifier.height(6.dp))

        Button(
            onClick = {
                intentoEnvio = true
                val valido = ValidadorFormulario.correo(correo) == null &&
                    ValidadorFormulario.direccion(direccion) == null &&
                    ValidadorFormulario.clave(nuevaClave) == null &&
                    ValidadorFormulario.confirmarClave(nuevaClave, confirmarClave) == null
                if (valido) {
                    onRecuperar(correo.trim(), direccion.trim(), nuevaClave)
                }
            },
            enabled = !cargando,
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
                Text("Restablecer contraseña")
            }
        }

        TextButton(onClick = onVolver) {
            Text("Volver a iniciar sesión")
        }
    }
}
