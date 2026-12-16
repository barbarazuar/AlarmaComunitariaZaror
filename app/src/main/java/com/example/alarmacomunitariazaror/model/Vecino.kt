package com.example.alarmacomunitariazaror.model

// Contacto simple. Todos los datos de este proyecto son ficticios.
// id = id en ms-usuarios (null en los contactos de demostracion, que no se pueden cambiar de rol).
data class Vecino(val nombre: String, val direccion: String, val rol: String, val id: Long? = null)
