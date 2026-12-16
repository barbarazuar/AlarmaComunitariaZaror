package com.example.alarmacomunitariazaror.data.remote

import com.google.gson.annotations.SerializedName

// ---------- ms-alertas (puerto 8082) ----------
// Los nombres coinciden con los records Java AlertaRequest / AlertaResponse / EstadoRequest.

data class AlertaRequestRemoto(
    val vecinoNombre: String,
    val usuarioId: Long? = null,
    val ubicacion: String,
    val fechaHora: Long? = null,
    val tipoEmergencia: String,
    val descripcion: String? = null
)

data class AlertaRemota(
    val id: Long,
    val vecinoNombre: String,
    val usuarioId: Long? = null,
    val ubicacion: String,
    val fechaHora: Long,
    val tipoEmergencia: String,
    val descripcion: String? = null,
    val estado: String = "ACTIVA",     // "ACTIVA" o "ATENDIDA"
    val tieneFoto: Boolean = false     // true si el servidor guarda la foto de esta alerta
)

data class EstadoRequestRemoto(val estado: String)

// ---------- ms-usuarios (puerto 8081) ----------

data class RegistroRequestRemoto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val direccion: String,
    val rol: String? = null   // opcional: el servidor deja VECINO si no viene (solo acepta VECINO u OBSERVADOR)
)

data class LoginRequestRemoto(val correo: String, val clave: String)

data class ActualizarUsuarioRequestRemoto(val nombre: String, val direccion: String)

// Body de POST /api/usuarios/recuperar-clave: la direccion registrada verifica a la persona
data class RecuperarClaveRequestRemoto(val correo: String, val direccion: String, val nuevaClave: String)

// Body de PATCH /api/usuarios/{id}/rol: solicitanteId es el usuario conectado y debe ser DIRECTIVA
data class CambiarRolRequestRemoto(val rol: String, val solicitanteId: Long)

data class UsuarioRemoto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val direccion: String,
    val rol: String? = null   // null si el servidor es anterior a los roles
)

// Formato de error de los dos microservicios: { status, mensaje, errores: {campo: mensaje} }
data class ErrorRemoto(
    val status: Int = 0,
    val mensaje: String? = null,
    val errores: Map<String, String>? = null
)

// ---------- API externa: Open-Meteo (clima actual, sin clave) ----------

data class ClimaRespuesta(val current: ClimaActual? = null)

data class ClimaActual(
    @SerializedName("temperature_2m") val temperatura: Double,
    @SerializedName("wind_speed_10m") val viento: Double,
    @SerializedName("weather_code") val codigo: Int
)
