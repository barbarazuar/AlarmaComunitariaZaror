package com.example.alarmacomunitariazaror.data.repository

import com.example.alarmacomunitariazaror.data.remote.ResultadoRemoto
import com.example.alarmacomunitariazaror.model.Alerta
import com.example.alarmacomunitariazaror.model.Clima
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.Usuario
import com.example.alarmacomunitariazaror.model.Vecino
import kotlinx.coroutines.flow.Flow

// Contrato de datos que permite probar los ViewModel sin Android, Room ni red.
interface RepositorioAlarma {
    val alertas: Flow<List<Alerta>>
    suspend fun guardarAlerta(alerta: Alerta): EstadoEnvio
    suspend fun refrescarAlertas(): ResultadoRemoto<Int>
    suspend fun cambiarEstado(alerta: Alerta, nuevoEstado: String): ResultadoRemoto<Unit>
    suspend fun editarAlerta(alerta: Alerta): ResultadoRemoto<Unit>
    suspend fun eliminarAlerta(alerta: Alerta): ResultadoRemoto<Unit>
    suspend fun registrarUsuario(
        nombre: String,
        correo: String,
        clave: String,
        direccion: String,
        rol: RolUsuario = RolUsuario.VECINO
    ): ResultadoAuth
    suspend fun iniciarSesion(correo: String, clave: String): ResultadoAuth
    // PUT /api/usuarios/{id}: cambia nombre y direccion del usuario conectado y actualiza Room
    suspend fun actualizarPerfil(usuario: Usuario, nombre: String, direccion: String): ResultadoAuth
    // POST /api/usuarios/recuperar-clave: la direccion registrada verifica a la persona (requiere conexion)
    suspend fun recuperarClave(correo: String, direccion: String, nuevaClave: String): ResultadoAuth
    // PATCH /api/usuarios/{id}/rol: solo lo acepta el servidor si el solicitante es DIRECTIVA
    suspend fun cambiarRolUsuario(id: Long, nuevoRol: RolUsuario, solicitanteId: Long): ResultadoRemoto<Unit>
    suspend fun obtenerVecinos(): ResultadoRemoto<List<Vecino>>
    suspend fun obtenerClima(latitud: Double, longitud: Double): ResultadoRemoto<Clima>
}
