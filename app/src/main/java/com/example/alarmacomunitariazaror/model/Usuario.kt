package com.example.alarmacomunitariazaror.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// indices unique = no pueden existir dos usuarios con el mismo correo.
@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val correo: String,
    val claveHash: String,   // NUNCA guardamos la contrasena tal cual, solo su "huella" SHA-256
    val direccion: String,   // ej: "Los Jazmines 425" (ficticia en pruebas)
    val remoteId: Long? = null, // id en ms-usuarios; null = cuenta creada sin conexion
    val rol: String = RolUsuario.VECINO.name // VECINO, DELEGADO, DIRECTIVA u OBSERVADOR (viene del servidor)
)

// Rol tipado del usuario; un texto desconocido se trata como VECINO (el rol con menos privilegios de escritura).
val Usuario.rolUsuario: RolUsuario get() = RolUsuario.desde(rol)
