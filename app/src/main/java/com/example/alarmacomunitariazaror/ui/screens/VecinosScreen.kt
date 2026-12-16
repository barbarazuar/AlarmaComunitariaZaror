package com.example.alarmacomunitariazaror.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.Vecino
import com.example.alarmacomunitariazaror.model.VecinosUiState

// Vecinos del sector: vienen de ms-usuarios; sin conexion se muestran contactos de demostracion.
// Si el usuario tiene rol DIRECTIVA (puedeGestionarRoles = true), permite cambiar el rol de cada vecino.
@Composable
fun VecinosScreen(
    estado: VecinosUiState,
    puedeGestionarRoles: Boolean = false,
    onCambiarRol: ((Vecino, RolUsuario) -> Unit)? = null
) {
    var vecinoSeleccionado by remember { mutableStateOf<Vecino?>(null) }
    var rolElegido by remember { mutableStateOf(RolUsuario.VECINO) }

    vecinoSeleccionado?.let { vecino ->
        AlertDialog(
            onDismissRequest = { vecinoSeleccionado = null },
            title = { Text("Asignar rol a ${vecino.nombre}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RolUsuario.entries.forEach { rol ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rolElegido = rol }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(selected = rolElegido == rol, onClick = { rolElegido = rol })
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(rol.etiqueta, fontWeight = FontWeight.Bold)
                                Text(rol.resumenPrivilegios(), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCambiarRol?.invoke(vecino, rolElegido)
                    vecinoSeleccionado = null
                }) { Text("Aplicar rol") }
            },
            dismissButton = {
                TextButton(onClick = { vecinoSeleccionado = null }) { Text("Cancelar") }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                if (estado.desdeServidor) "Vecinos registrados en el sector"
                else "Contactos del sector (datos ficticios)",
                style = MaterialTheme.typography.titleMedium
            )
        }
        if (estado.cargando) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        estado.aviso?.let { aviso -> item { Text(aviso, style = MaterialTheme.typography.bodySmall) } }
        items(estado.vecinos) { vecino ->
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(vecino.nombre) },
                    supportingContent = { Text("${vecino.direccion} · ${vecino.rol}") },
                    leadingContent = { Icon(Icons.Filled.Person, contentDescription = null) },
                    trailingContent = if (puedeGestionarRoles && onCambiarRol != null) {
                        {
                            IconButton(onClick = {
                                vecinoSeleccionado = vecino
                                rolElegido = RolUsuario.desde(vecino.rol)
                            }) {
                                Icon(Icons.Filled.ManageAccounts, contentDescription = "Cambiar rol")
                            }
                        }
                    } else null
                )
            }
        }
    }
}
