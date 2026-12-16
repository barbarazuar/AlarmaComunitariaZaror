package com.example.alarmacomunitariazaror.model

import android.net.Uri

// ---------- REGISTRO ----------
// Un mensaje de error (o null) por cada campo del formulario
data class RegistroErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val confirmar: String? = null,
    val direccion: String? = null,
    val terminos: String? = null
) {
    // true si al menos un campo tiene error
    fun hayErrores(): Boolean =
        listOfNotNull(nombre, correo, clave, confirmar, direccion, terminos).isNotEmpty()
}

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val direccion: String = "",
    val aceptaTerminos: Boolean = false,
    val rol: RolUsuario = RolUsuario.VECINO,   // tipo de cuenta elegido (solo VECINO u OBSERVADOR)
    val errores: RegistroErrores = RegistroErrores(),
    val cargando: Boolean = false,        // muestra la ruedita en el botón
    val errorGeneral: String? = null,     // error del servidor que no pertenece a un campo
    val registroExitoso: Boolean = false  // avisa a la pantalla que debe navegar
)

// ---------- LOGIN ----------
data class LoginUiState(
    val correo: String = "",
    val clave: String = "",
    val errorCorreo: String? = null,
    val errorClave: String? = null,
    val errorGeneral: String? = null,     // "Correo o contraseña incorrectos"
    val cargando: Boolean = false,
    val sesionIniciada: Boolean = false
)

// ---------- PERFIL (editar nombre y direccion del usuario conectado) ----------
data class PerfilUiState(
    val cargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null
)

// ---------- RECUPERAR CLAVE ----------
data class RecuperarClaveUiState(
    val cargando: Boolean = false,
    val recuperada: Boolean = false,      // true cuando el servidor ya cambio la clave
    val mensajeExito: String? = null,
    val mensajeError: String? = null
)

// ---------- PANEL DE ALARMA (formulario de nueva alerta) ----------
data class AlertaErrores(val tipo: String? = null, val descripcion: String? = null) {
    fun hayErrores(): Boolean = tipo != null || descripcion != null
}

data class PanelUiState(
    val tipo: TipoEmergencia? = null,
    val descripcion: String = "",
    val errores: AlertaErrores = AlertaErrores(),
    val ubicacion: String = "Ubicación no disponible",
    val fotoUri: Uri? = null,             // foto opcional tomada con la cámara
    val guardando: Boolean = false,
    val enviadaAlServidor: Boolean = false, // false = quedó solo en el teléfono (sin conexión)
    val alarmaActiva: Boolean = false,    // true mientras suena la alarma
    val mensajeExito: Boolean = false,
    val mensajeError: String? = null
)

// ---------- HISTORIAL (datos remotos) ----------
data class AlertasUiState(
    val refrescando: Boolean = false,
    val mensaje: String? = null           // resultado de la última operación contra el servidor
)

// ---------- API EXTERNA: clima del sector ----------
data class ClimaUiState(
    val cargando: Boolean = false,
    val clima: Clima? = null,
    val error: String? = null
)

// ---------- VECINOS (remotos, con respaldo local) ----------
data class VecinosUiState(
    val cargando: Boolean = false,
    val vecinos: List<Vecino> = emptyList(),
    val desdeServidor: Boolean = false,
    val aviso: String? = null
)
