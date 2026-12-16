package com.example.alarmacomunitariazaror.data.repository

import android.content.Context
import com.example.alarmacomunitariazaror.data.local.AlertaDao
import com.example.alarmacomunitariazaror.data.local.AppDatabase
import com.example.alarmacomunitariazaror.data.local.UsuarioDao
import com.example.alarmacomunitariazaror.data.remote.ActualizarUsuarioRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.AlertaRemota
import com.example.alarmacomunitariazaror.data.remote.AlertaRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.AlertasApi
import com.example.alarmacomunitariazaror.data.remote.CambiarRolRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.ClimaApi
import com.example.alarmacomunitariazaror.data.remote.EstadoRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.LoginRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.RecuperarClaveRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.RegistroRequestRemoto
import com.example.alarmacomunitariazaror.data.remote.ResultadoRemoto
import com.example.alarmacomunitariazaror.data.remote.RetrofitClient
import com.example.alarmacomunitariazaror.data.remote.UsuarioRemoto
import com.example.alarmacomunitariazaror.data.remote.UsuariosApi
import com.example.alarmacomunitariazaror.data.remote.llamar
import com.example.alarmacomunitariazaror.model.Alerta
import com.example.alarmacomunitariazaror.model.Clima
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.Usuario
import com.example.alarmacomunitariazaror.model.Vecino
import com.example.alarmacomunitariazaror.model.descripcionClima
import com.example.alarmacomunitariazaror.nativo.ManejadorFoto
import com.example.alarmacomunitariazaror.util.sha256
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

// Resultado de guardar una alerta: llego al servidor o quedo solo en el telefono
enum class EstadoEnvio { SINCRONIZADA, SOLO_LOCAL }

// Resultado de registrar o iniciar sesion
sealed class ResultadoAuth {
    // enLinea = false significa que se resolvio con los datos guardados en el telefono
    data class Exito(val usuario: Usuario, val enLinea: Boolean) : ResultadoAuth()
    data object CorreoDuplicado : ResultadoAuth()
    data object CredencialesInvalidas : ResultadoAuth()
    data class Error(val mensaje: String) : ResultadoAuth()
}

// Regla de datos de la app (la persona 3 la define, ver README):
//  - Room es la fuente que ve la interfaz: la pantalla siempre lee de la base local.
//  - Al crear una alerta se guarda primero en Room y despues se envia a ms-alertas.
//    Sin conexion queda como pendiente (remoteId = null) y se reenvia en la proxima sincronizacion.
//  - Actualizar o eliminar una alerta ya enviada exige conexion, para no dejar el servidor distinto.
//  - Registro e inicio de sesion usan ms-usuarios; sin conexion se acepta la cuenta guardada en el telefono.
class AlarmaRepository(
    private val alertaDao: AlertaDao,
    private val usuarioDao: UsuarioDao,
    private val alertasApi: AlertasApi,
    private val usuariosApi: UsuariosApi,
    private val climaApi: ClimaApi,
    private val urlClima: String = RetrofitClient.URL_CLIMA,
    // Lectura y escritura de fotos del telefono. En las pruebas se reemplazan; por defecto no hacen nada.
    private val leerFoto: suspend (String) -> ByteArray? = { null },
    private val guardarFotoDescargada: suspend (Long, ByteArray) -> String? = { _, _ -> null }
) : RepositorioAlarma {
    // Historial reactivo: la UI se actualiza sola cuando cambia Room
    override val alertas: Flow<List<Alerta>> = alertaDao.observarTodas()

    // ---------------------------------------------------------------- Alertas

    // Guarda en Room y trata de enviar al microservicio. Si Room falla, lanza la excepcion.
    // El usuarioRemotoId viaja dentro de la alerta, asi tambien se envia al reintentar.
    override suspend fun guardarAlerta(alerta: Alerta): EstadoEnvio {
        val id = alertaDao.insertar(alerta.copy(sincronizada = false, remoteId = null)).toInt()
        return enviar(alerta.copy(id = id))
    }

    private suspend fun enviar(local: Alerta): EstadoEnvio =
        when (val r = llamar { alertasApi.crear(local.aRequest()) }) {
            is ResultadoRemoto.Exito -> {
                val enviada = local.copy(remoteId = r.datos.id, estado = r.datos.estado, sincronizada = true)
                alertaDao.actualizar(enviada)
                subirFoto(enviada)
                EstadoEnvio.SINCRONIZADA
            }
            else -> EstadoEnvio.SOLO_LOCAL
        }

    // PUT de la foto de una alerta ya enviada. Si falla no pasa nada: se reintenta al refrescar el historial.
    private suspend fun subirFoto(alerta: Alerta) {
        val uri = alerta.fotoUri ?: return
        val remoteId = alerta.remoteId ?: return
        val bytes = leerFoto(uri) ?: return
        llamar { alertasApi.subirFoto(remoteId, bytes.toRequestBody("image/jpeg".toMediaType())) }
    }

    // GET de la foto de una alerta que el telefono todavia no tiene; devuelve la direccion local guardada
    private suspend fun descargarFoto(remoteId: Long): String? {
        val r = llamar { alertasApi.bajarFoto(remoteId) }
        if (r !is ResultadoRemoto.Exito) return null
        return guardarFotoDescargada(remoteId, r.datos.bytes())
    }

    // Envia las alertas creadas sin conexion. Se detiene al primer fallo de red. Devuelve cuantas subio.
    suspend fun sincronizarPendientes(): Int {
        var enviadas = 0
        for (alerta in alertaDao.pendientes()) {
            if (enviar(alerta) == EstadoEnvio.SINCRONIZADA) enviadas++ else break
        }
        return enviadas
    }

    // Sube lo pendiente y despues descarga el estado del servidor a Room.
    // Devuelve cuantas alertas hay en el servidor, o el motivo del fallo.
    override suspend fun refrescarAlertas(): ResultadoRemoto<Int> {
        sincronizarPendientes()
        return when (val r = llamar { alertasApi.listar() }) {
            is ResultadoRemoto.Exito -> {
                r.datos.forEach { guardarRemota(it) }
                alertaDao.eliminarSincronizadasFueraDe(r.datos.map { it.id })
                ResultadoRemoto.Exito(r.datos.size)
            }
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }
    }

    private suspend fun guardarRemota(remota: AlertaRemota) {
        val existente = alertaDao.buscarPorRemoteId(remota.id)
        if (existente == null) {
            val id = alertaDao.insertar(remota.aLocal()).toInt()
            // Alerta nueva para este telefono: si el servidor tiene su foto, se descarga
            if (remota.tieneFoto) {
                descargarFoto(remota.id)?.let { alertaDao.actualizar(remota.aLocal().copy(id = id, fotoUri = it)) }
            }
        } else {
            // Se conserva la foto local; si el servidor no la tiene, se vuelve a subir
            val actual = remota.aLocal().copy(id = existente.id, fotoUri = existente.fotoUri)
            alertaDao.actualizar(actual)
            if (existente.fotoUri != null && !remota.tieneFoto) {
                subirFoto(actual)
            } else if (existente.fotoUri == null && remota.tieneFoto) {
                descargarFoto(remota.id)?.let { alertaDao.actualizar(actual.copy(fotoUri = it)) }
            }
        }
    }

    override suspend fun cambiarEstado(alerta: Alerta, nuevoEstado: String): ResultadoRemoto<Unit> {
        val remoteId = alerta.remoteId
        if (remoteId == null) {
            alertaDao.actualizar(alerta.copy(estado = nuevoEstado))
            return ResultadoRemoto.Exito(Unit)
        }
        return when (val r = llamar { alertasApi.cambiarEstado(remoteId, EstadoRequestRemoto(nuevoEstado)) }) {
            is ResultadoRemoto.Exito -> {
                alertaDao.actualizar(alerta.copy(estado = r.datos.estado))
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }
    }

    // PUT: reemplaza los datos de la alerta en el servidor y en Room
    override suspend fun editarAlerta(alerta: Alerta): ResultadoRemoto<Unit> {
        val remoteId = alerta.remoteId
        if (remoteId == null) {
            alertaDao.actualizar(alerta)
            return ResultadoRemoto.Exito(Unit)
        }
        return when (val r = llamar { alertasApi.actualizar(remoteId, alerta.aRequest()) }) {
            is ResultadoRemoto.Exito -> {
                alertaDao.actualizar(r.datos.aLocal().copy(id = alerta.id, fotoUri = alerta.fotoUri))
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }
    }

    override suspend fun eliminarAlerta(alerta: Alerta): ResultadoRemoto<Unit> {
        val remoteId = alerta.remoteId
        if (remoteId != null) {
            val r = llamar { alertasApi.eliminar(remoteId) }
            // 404 = el servidor ya no la tiene, asi que igual se borra de Room
            val yaNoExiste = r is ResultadoRemoto.ErrorHttp && r.codigo == 404
            if (r !is ResultadoRemoto.Exito && !yaNoExiste) {
                return when (r) {
                    is ResultadoRemoto.ErrorHttp -> r
                    is ResultadoRemoto.SinConexion -> r
                    is ResultadoRemoto.Exito -> ResultadoRemoto.Exito(Unit)
                }
            }
        }
        alertaDao.eliminar(alerta)
        return ResultadoRemoto.Exito(Unit)
    }

    // ---------------------------------------------------------------- Usuarios

    override suspend fun registrarUsuario(
        nombre: String,
        correo: String,
        clave: String,
        direccion: String,
        rol: RolUsuario
    ): ResultadoAuth {
        val correoNormal = correo.trim().lowercase()
        val datos = RegistroRequestRemoto(nombre.trim(), correoNormal, clave, direccion.trim(), rol.name)
        return when (val r = llamar { usuariosApi.registrar(datos) }) {
            is ResultadoRemoto.Exito -> ResultadoAuth.Exito(guardarCuenta(r.datos, clave), enLinea = true)
            is ResultadoRemoto.ErrorHttp ->
                if (r.codigo == 409) ResultadoAuth.CorreoDuplicado else ResultadoAuth.Error(r.mensaje)
            is ResultadoRemoto.SinConexion -> {
                // Sin servidor la cuenta se crea solo en el telefono para poder seguir usando la app
                if (usuarioDao.buscarPorCorreo(correoNormal) != null) {
                    ResultadoAuth.CorreoDuplicado
                } else {
                    val nuevo = Usuario(
                        nombre = datos.nombre, correo = correoNormal,
                        claveHash = clave.sha256(), direccion = datos.direccion, rol = rol.name
                    )
                    usuarioDao.insertar(nuevo)
                    ResultadoAuth.Exito(usuarioDao.buscarPorCorreo(correoNormal) ?: nuevo, enLinea = false)
                }
            }
        }
    }

    override suspend fun iniciarSesion(correo: String, clave: String): ResultadoAuth {
        val correoNormal = correo.trim().lowercase()
        return when (val r = llamar { usuariosApi.login(LoginRequestRemoto(correoNormal, clave)) }) {
            is ResultadoRemoto.Exito -> ResultadoAuth.Exito(guardarCuenta(r.datos, clave), enLinea = true)
            is ResultadoRemoto.ErrorHttp ->
                if (r.codigo == 401) ResultadoAuth.CredencialesInvalidas else ResultadoAuth.Error(r.mensaje)
            is ResultadoRemoto.SinConexion -> {
                val local = usuarioDao.buscarPorCorreo(correoNormal)
                when {
                    local == null -> ResultadoAuth.Error("Sin conexión y no hay una cuenta guardada en este dispositivo")
                    local.claveHash == clave.sha256() -> ResultadoAuth.Exito(local, enLinea = false)
                    else -> ResultadoAuth.CredencialesInvalidas
                }
            }
        }
    }

    // Copia la cuenta del servidor a Room para poder iniciar sesion sin conexion despues
    private suspend fun guardarCuenta(remoto: UsuarioRemoto, clave: String): Usuario {
        val existente = usuarioDao.buscarPorCorreo(remoto.correo)
        val actualizado = Usuario(
            id = existente?.id ?: 0,
            nombre = remoto.nombre,
            correo = remoto.correo,
            claveHash = clave.sha256(),
            direccion = remoto.direccion,
            remoteId = remoto.id,
            // El rol manda el servidor; si no lo informa se conserva el que ya tenia la cuenta
            rol = remoto.rol?.let { RolUsuario.desde(it).name } ?: existente?.rol ?: RolUsuario.VECINO.name
        )
        if (existente == null) usuarioDao.insertar(actualizado) else usuarioDao.actualizar(actualizado)
        return usuarioDao.buscarPorCorreo(remoto.correo) ?: actualizado
    }

    // Editar el perfil de una cuenta ya sincronizada exige conexion, para no dejar el servidor distinto.
    // Una cuenta creada sin conexion (remoteId = null) solo existe en el telefono y se actualiza en Room.
    override suspend fun actualizarPerfil(usuario: Usuario, nombre: String, direccion: String): ResultadoAuth {
        val nombreLimpio = nombre.trim()
        val direccionLimpia = direccion.trim()
        val remoteId = usuario.remoteId
        if (remoteId == null) {
            val local = usuario.copy(nombre = nombreLimpio, direccion = direccionLimpia)
            usuarioDao.actualizar(local)
            return ResultadoAuth.Exito(local, enLinea = false)
        }
        val datos = ActualizarUsuarioRequestRemoto(nombreLimpio, direccionLimpia)
        return when (val r = llamar { usuariosApi.actualizar(remoteId, datos) }) {
            is ResultadoRemoto.Exito -> {
                val actualizado = usuario.copy(
                    nombre = r.datos.nombre,
                    direccion = r.datos.direccion,
                    rol = r.datos.rol?.let { RolUsuario.desde(it).name } ?: usuario.rol
                )
                usuarioDao.actualizar(actualizado)
                ResultadoAuth.Exito(actualizado, enLinea = true)
            }
            is ResultadoRemoto.ErrorHttp -> ResultadoAuth.Error(r.mensaje)
            is ResultadoRemoto.SinConexion ->
                ResultadoAuth.Error("Sin conexión: necesitas conexión con el servidor para guardar tu perfil")
        }
    }

    // Solo se puede con el servidor: la direccion registrada se verifica en ms-usuarios.
    // Si sale bien, Room guarda la clave nueva para que el inicio de sesion sin conexion tambien la acepte.
    override suspend fun recuperarClave(correo: String, direccion: String, nuevaClave: String): ResultadoAuth {
        val datos = RecuperarClaveRequestRemoto(correo.trim().lowercase(), direccion.trim(), nuevaClave)
        return when (val r = llamar { usuariosApi.recuperarClave(datos) }) {
            is ResultadoRemoto.Exito -> ResultadoAuth.Exito(guardarCuenta(r.datos, nuevaClave), enLinea = true)
            is ResultadoRemoto.ErrorHttp ->
                if (r.codigo == 401) ResultadoAuth.CredencialesInvalidas else ResultadoAuth.Error(r.mensaje)
            is ResultadoRemoto.SinConexion ->
                ResultadoAuth.Error("Sin conexión: necesitas conexión con el servidor para recuperar tu clave")
        }
    }

    // Solo la DIRECTIVA puede cambiar roles; el servidor lo valida con solicitanteId (403 si no lo es).
    // Si la cuenta tambien esta en este telefono, se actualiza su rol en Room.
    override suspend fun cambiarRolUsuario(id: Long, nuevoRol: RolUsuario, solicitanteId: Long): ResultadoRemoto<Unit> =
        when (val r = llamar { usuariosApi.cambiarRol(id, CambiarRolRequestRemoto(nuevoRol.name, solicitanteId)) }) {
            is ResultadoRemoto.Exito -> {
                usuarioDao.buscarPorCorreo(r.datos.correo)?.let {
                    usuarioDao.actualizar(it.copy(rol = RolUsuario.desde(r.datos.rol ?: nuevoRol.name).name))
                }
                ResultadoRemoto.Exito(Unit)
            }
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }

    // Los vecinos del sector son las cuentas registradas en ms-usuarios
    override suspend fun obtenerVecinos(): ResultadoRemoto<List<Vecino>> =
        when (val r = llamar { usuariosApi.listar() }) {
            is ResultadoRemoto.Exito ->
                ResultadoRemoto.Exito(
                    r.datos.map { Vecino(it.nombre, it.direccion, RolUsuario.desde(it.rol).etiqueta, it.id) }
                )
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }

    // ---------------------------------------------------------------- API externa

    override suspend fun obtenerClima(latitud: Double, longitud: Double): ResultadoRemoto<Clima> =
        when (val r = llamar { climaApi.climaActual(urlClima, latitud, longitud) }) {
            is ResultadoRemoto.Exito -> {
                val actual = r.datos.current
                if (actual == null) {
                    ResultadoRemoto.ErrorHttp(200, "La API de clima no entregó datos")
                } else {
                    ResultadoRemoto.Exito(Clima(actual.temperatura, actual.viento, descripcionClima(actual.codigo)))
                }
            }
            is ResultadoRemoto.ErrorHttp -> r
            is ResultadoRemoto.SinConexion -> r
        }

    companion object {
        fun crear(context: Context): AlarmaRepository {
            val db = AppDatabase.obtener(context)
            return AlarmaRepository(
                alertaDao = db.alertaDao(),
                usuarioDao = db.usuarioDao(),
                alertasApi = RetrofitClient.alertasApi,
                usuariosApi = RetrofitClient.usuariosApi,
                climaApi = RetrofitClient.climaApi,
                leerFoto = { uri -> withContext(Dispatchers.IO) { ManejadorFoto.leerYReducir(context, uri) } },
                guardarFotoDescargada = { id, bytes ->
                    withContext(Dispatchers.IO) { ManejadorFoto.guardarDescargada(context, id, bytes) }
                }
            )
        }
    }
}

// ---- Conversion entre el modelo de Room y el del servidor ----

private fun Alerta.aRequest() = AlertaRequestRemoto(
    vecinoNombre = vecinoNombre,
    usuarioId = usuarioRemotoId,
    ubicacion = ubicacion,
    fechaHora = fechaHora,
    tipoEmergencia = tipoEmergencia,
    descripcion = descripcion
)

private fun AlertaRemota.aLocal() = Alerta(
    vecinoNombre = vecinoNombre,
    ubicacion = ubicacion,
    fechaHora = fechaHora,
    tipoEmergencia = tipoEmergencia,
    descripcion = descripcion.orEmpty(),
    remoteId = id,
    usuarioRemotoId = usuarioId,
    estado = estado,
    sincronizada = true
)
