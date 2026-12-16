package com.example.alarmacomunitariazaror.model

/**
 * Los 4 roles de la junta de vecinos definidos en ms-usuarios (RolUsuario.java).
 * Cada constante define sus privilegios de forma polimórfica (IE1.3.1).
 */
enum class RolUsuario(
    val etiqueta: String,
    val puedeActivarAlarmas: Boolean,
    val puedeMarcarAtendida: Boolean,
    val puedeGestionarCualquierAlerta: Boolean,
    val puedeGestionarRoles: Boolean
) {
    VECINO(
        etiqueta = "Vecino",
        puedeActivarAlarmas = true,
        puedeMarcarAtendida = false,
        puedeGestionarCualquierAlerta = false,
        puedeGestionarRoles = false
    ) {
        override fun resumenPrivilegios(): String =
            "Activa alarmas, consulta historial y gestiona sus propias alertas."
    },

    DELEGADO(
        etiqueta = "Delegado",
        puedeActivarAlarmas = true,
        puedeMarcarAtendida = true,
        puedeGestionarCualquierAlerta = false,
        puedeGestionarRoles = false
    ) {
        override fun resumenPrivilegios(): String =
            "Activa alarmas, gestiona sus alertas y marca emergencias como atendidas."
    },

    DIRECTIVA(
        etiqueta = "Directiva",
        puedeActivarAlarmas = true,
        puedeMarcarAtendida = true,
        puedeGestionarCualquierAlerta = true,
        puedeGestionarRoles = true
    ) {
        override fun resumenPrivilegios(): String =
            "Administrador: gestiona cualquier alerta y asigna roles a los vecinos."
    },

    OBSERVADOR(
        etiqueta = "Observador",
        puedeActivarAlarmas = false,
        puedeMarcarAtendida = false,
        puedeGestionarCualquierAlerta = false,
        puedeGestionarRoles = false
    ) {
        override fun resumenPrivilegios(): String =
            "Solo lectura: monitorea clima, vecinos e historial sin activar alarmas."
    };

    abstract fun resumenPrivilegios(): String

    fun esSoloLectura(): Boolean = !puedeActivarAlarmas

    fun puedeModificarAlerta(autorAlerta: String, usuarioActual: String): Boolean =
        puedeGestionarCualquierAlerta ||
            (puedeActivarAlarmas && autorAlerta.equals(usuarioActual, ignoreCase = true))

    companion object {
        val rolesAutoRegistro: List<RolUsuario> = listOf(VECINO, OBSERVADOR)

        fun desde(valor: String?): RolUsuario =
            entries.firstOrNull { it.name.equals(valor?.trim(), ignoreCase = true) } ?: VECINO
    }
}
