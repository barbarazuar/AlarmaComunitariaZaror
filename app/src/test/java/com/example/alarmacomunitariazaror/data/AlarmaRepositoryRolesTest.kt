package com.example.alarmacomunitariazaror.data

import com.example.alarmacomunitariazaror.data.remote.AlertasApi
import com.example.alarmacomunitariazaror.data.remote.ClimaApi
import com.example.alarmacomunitariazaror.data.remote.ResultadoRemoto
import com.example.alarmacomunitariazaror.data.remote.RetrofitClient
import com.example.alarmacomunitariazaror.data.remote.UsuariosApi
import com.example.alarmacomunitariazaror.data.repository.AlarmaRepository
import com.example.alarmacomunitariazaror.data.repository.ResultadoAuth
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.Usuario
import com.example.alarmacomunitariazaror.util.sha256
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Perfil, recuperacion de clave y roles contra un MockWebServer (misma tecnica que AlarmaRepositoryTest).
class AlarmaRepositoryRolesTest {

    private lateinit var servidor: MockWebServer
    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var repo: AlarmaRepository

    @Before
    fun preparar() {
        servidor = MockWebServer().also { it.start() }
        usuarioDao = FakeUsuarioDao()
        repo = crearRepo(servidor.url("/").toString())
    }

    @After
    fun cerrar() {
        runCatching { servidor.shutdown() }
    }

    private fun crearRepo(base: String) = AlarmaRepository(
        alertaDao = FakeAlertaDao(),
        usuarioDao = usuarioDao,
        alertasApi = RetrofitClient.crear(base, AlertasApi::class.java),
        usuariosApi = RetrofitClient.crear(base, UsuariosApi::class.java),
        climaApi = RetrofitClient.crear(base, ClimaApi::class.java),
        urlClima = base + "v1/forecast"
    )

    private fun repoSinServidor() = crearRepo("http://localhost:1/")

    private fun json(codigo: Int, cuerpo: String = "") =
        MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(cuerpo)

    private fun usuarioJson(id: Long = 4, nombre: String = "Ana Demo", direccion: String = "Calle 123", rol: String? = "VECINO") =
        """{"id":$id,"nombre":"$nombre","correo":"ana@demo.cl","direccion":"$direccion"""" +
            (rol?.let { ""","rol":"$it"""" } ?: "") + "}"

    private suspend fun cuentaLocal(remoteId: Long? = 4, rol: String = "VECINO"): Usuario {
        usuarioDao.insertar(
            Usuario(
                nombre = "Ana Demo", correo = "ana@demo.cl", claveHash = "secreta1".sha256(),
                direccion = "Calle 123", remoteId = remoteId, rol = rol
            )
        )
        return usuarioDao.buscarPorCorreo("ana@demo.cl")!!
    }

    // ------------------------------------------------------------------ rol en registro e inicio de sesion

    @Test
    fun `registrar envia el rol elegido y lo guarda en Room`() = runTest {
        servidor.enqueue(json(201, usuarioJson(rol = "OBSERVADOR")))

        val r = repo.registrarUsuario("Ana Demo", "ana@demo.cl", "secreta1", "Calle 123", RolUsuario.OBSERVADOR)

        assertTrue(r is ResultadoAuth.Exito)
        assertTrue(servidor.takeRequest().body.readUtf8().contains("\"rol\":\"OBSERVADOR\""))
        assertEquals("OBSERVADOR", usuarioDao.buscarPorCorreo("ana@demo.cl")?.rol)
    }

    @Test
    fun `registrar sin conexion crea la cuenta local con el rol elegido`() = runTest {
        val r = repoSinServidor().registrarUsuario("Ana Demo", "ana@demo.cl", "secreta1", "Calle 123", RolUsuario.OBSERVADOR)

        assertEquals("OBSERVADOR", (r as ResultadoAuth.Exito).usuario.rol)
    }

    @Test
    fun `iniciar sesion guarda el rol que informa el servidor`() = runTest {
        servidor.enqueue(json(200, usuarioJson(rol = "DIRECTIVA")))

        val r = repo.iniciarSesion("ana@demo.cl", "secreta1")

        assertEquals("DIRECTIVA", (r as ResultadoAuth.Exito).usuario.rol)
    }

    @Test
    fun `un servidor sin roles deja VECINO y no pisa el rol ya guardado`() = runTest {
        servidor.enqueue(json(200, usuarioJson(rol = null)))
        assertEquals("VECINO", (repo.iniciarSesion("ana@demo.cl", "secreta1") as ResultadoAuth.Exito).usuario.rol)

        usuarioDao.datos.clear()
        cuentaLocal(rol = "DELEGADO")
        servidor.enqueue(json(200, usuarioJson(rol = null)))
        assertEquals("DELEGADO", (repo.iniciarSesion("ana@demo.cl", "secreta1") as ResultadoAuth.Exito).usuario.rol)
    }

    @Test
    fun `un rol desconocido del servidor se guarda como VECINO`() = runTest {
        servidor.enqueue(json(200, usuarioJson(rol = "ADMIN")))

        assertEquals("VECINO", (repo.iniciarSesion("ana@demo.cl", "secreta1") as ResultadoAuth.Exito).usuario.rol)
    }

    // ------------------------------------------------------------------ perfil

    @Test
    fun `actualizar perfil envia PUT y guarda los datos nuevos en Room`() = runTest {
        val cuenta = cuentaLocal()
        servidor.enqueue(json(200, usuarioJson(nombre = "Ana Nueva", direccion = "Pasaje 9", rol = "DELEGADO")))

        val r = repo.actualizarPerfil(cuenta, "  Ana Nueva ", " Pasaje 9 ")

        val exito = r as ResultadoAuth.Exito
        assertTrue(exito.enLinea)
        assertEquals("Ana Nueva", exito.usuario.nombre)
        assertEquals("DELEGADO", exito.usuario.rol)
        val peticion = servidor.takeRequest()
        assertEquals("PUT", peticion.method)
        assertEquals("/api/usuarios/4", peticion.path)
        assertTrue(peticion.body.readUtf8().contains("\"nombre\":\"Ana Nueva\""))
        assertEquals("Pasaje 9", usuarioDao.buscarPorCorreo("ana@demo.cl")?.direccion)
    }

    @Test
    fun `actualizar perfil con error del servidor informa el mensaje y no cambia Room`() = runTest {
        val cuenta = cuentaLocal()
        servidor.enqueue(json(404, """{"status":404,"mensaje":"Usuario no encontrado"}"""))

        val r = repo.actualizarPerfil(cuenta, "Ana Nueva", "Pasaje 9")

        assertEquals(ResultadoAuth.Error("Usuario no encontrado"), r)
        assertEquals("Ana Demo", usuarioDao.buscarPorCorreo("ana@demo.cl")?.nombre)
    }

    @Test
    fun `actualizar perfil sin conexion de una cuenta sincronizada exige conexion`() = runTest {
        val cuenta = cuentaLocal()

        val r = repoSinServidor().actualizarPerfil(cuenta, "Ana Nueva", "Pasaje 9")

        assertTrue(r is ResultadoAuth.Error)
        assertEquals("Ana Demo", usuarioDao.buscarPorCorreo("ana@demo.cl")?.nombre)
    }

    @Test
    fun `actualizar perfil de una cuenta solo local se guarda en Room sin llamar al servidor`() = runTest {
        val cuenta = cuentaLocal(remoteId = null)

        val r = repo.actualizarPerfil(cuenta, "Ana Nueva", "Pasaje 9")

        assertEquals(false, (r as ResultadoAuth.Exito).enLinea)
        assertEquals("Ana Nueva", usuarioDao.buscarPorCorreo("ana@demo.cl")?.nombre)
        assertEquals(0, servidor.requestCount)
    }

    // ------------------------------------------------------------------ recuperar clave

    @Test
    fun `recuperar clave exitosa envia la direccion y deja la clave nueva en Room`() = runTest {
        cuentaLocal()
        servidor.enqueue(json(200, usuarioJson()))

        val r = repo.recuperarClave(" ANA@demo.cl ", " Calle 123 ", "nueva123")

        assertTrue(r is ResultadoAuth.Exito)
        val peticion = servidor.takeRequest()
        assertEquals("POST", peticion.method)
        assertEquals("/api/usuarios/recuperar-clave", peticion.path)
        val cuerpo = peticion.body.readUtf8()
        assertTrue(cuerpo.contains("\"correo\":\"ana@demo.cl\""))
        assertTrue(cuerpo.contains("\"direccion\":\"Calle 123\""))
        assertTrue(cuerpo.contains("\"nuevaClave\":\"nueva123\""))
        assertEquals("nueva123".sha256(), usuarioDao.buscarPorCorreo("ana@demo.cl")?.claveHash)
    }

    @Test
    fun `recuperar clave con direccion incorrecta devuelve credenciales invalidas`() = runTest {
        cuentaLocal()
        servidor.enqueue(json(401, """{"status":401,"mensaje":"La direccion no coincide"}"""))

        val r = repo.recuperarClave("ana@demo.cl", "Otra 1", "nueva123")

        assertEquals(ResultadoAuth.CredencialesInvalidas, r)
        assertEquals("secreta1".sha256(), usuarioDao.buscarPorCorreo("ana@demo.cl")?.claveHash)
    }

    @Test
    fun `recuperar clave de un correo inexistente devuelve el mensaje del servidor`() = runTest {
        servidor.enqueue(json(404, """{"status":404,"mensaje":"Usuario no encontrado"}"""))

        assertEquals(ResultadoAuth.Error("Usuario no encontrado"), repo.recuperarClave("x@demo.cl", "Calle 1", "nueva123"))
    }

    @Test
    fun `recuperar clave sin conexion pide conexion`() = runTest {
        val r = repoSinServidor().recuperarClave("ana@demo.cl", "Calle 123", "nueva123")

        assertTrue(r is ResultadoAuth.Error)
    }

    // ------------------------------------------------------------------ cambiar rol

    @Test
    fun `cambiar rol envia PATCH con el solicitante y actualiza el rol en Room`() = runTest {
        cuentaLocal()
        servidor.enqueue(json(200, usuarioJson(rol = "DELEGADO")))

        val r = repo.cambiarRolUsuario(4, RolUsuario.DELEGADO, 9)

        assertEquals(ResultadoRemoto.Exito(Unit), r)
        val peticion = servidor.takeRequest()
        assertEquals("PATCH", peticion.method)
        assertEquals("/api/usuarios/4/rol", peticion.path)
        val cuerpo = peticion.body.readUtf8()
        assertTrue(cuerpo.contains("\"rol\":\"DELEGADO\""))
        assertTrue(cuerpo.contains("\"solicitanteId\":9"))
        assertEquals("DELEGADO", usuarioDao.buscarPorCorreo("ana@demo.cl")?.rol)
    }

    @Test
    fun `cambiar rol sin ser directiva devuelve el error 403 del servidor`() = runTest {
        servidor.enqueue(json(403, """{"status":403,"mensaje":"Solo la directiva puede cambiar roles"}"""))

        val r = repo.cambiarRolUsuario(4, RolUsuario.DIRECTIVA, 9)

        assertEquals(ResultadoRemoto.ErrorHttp(403, "Solo la directiva puede cambiar roles"), r)
    }

    @Test
    fun `cambiar rol sin conexion informa sin conexion`() = runTest {
        assertTrue(repoSinServidor().cambiarRolUsuario(4, RolUsuario.DELEGADO, 9) is ResultadoRemoto.SinConexion)
    }

    // ------------------------------------------------------------------ vecinos con rol

    @Test
    fun `los vecinos del servidor traen id y rol legible`() = runTest {
        servidor.enqueue(json(200, "[" + usuarioJson(id = 4, rol = "DELEGADO") + "," + usuarioJson(id = 5, rol = null) + "]"))

        val r = repo.obtenerVecinos() as ResultadoRemoto.Exito

        assertEquals(listOf(4L, 5L), r.datos.map { it.id })
        assertEquals(listOf("Delegado", "Vecino"), r.datos.map { it.rol })
    }
}
