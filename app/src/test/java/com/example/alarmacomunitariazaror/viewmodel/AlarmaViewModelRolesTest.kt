package com.example.alarmacomunitariazaror.viewmodel

import com.example.alarmacomunitariazaror.data.remote.ResultadoRemoto
import com.example.alarmacomunitariazaror.model.RolUsuario
import com.example.alarmacomunitariazaror.model.Usuario
import com.example.alarmacomunitariazaror.model.Vecino
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// Cambio de rol de un vecino desde AlarmaViewModel (solo DIRECTIVA).
@OptIn(ExperimentalCoroutinesApi::class)
class AlarmaViewModelRolesTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var repo: FakeRepositorio
    private lateinit var vm: AlarmaViewModel

    // El ViewModel se crea despues de que la regla fija Dispatchers.Main (usa viewModelScope al construirse)
    @Before fun prepararDependencias() { repo = FakeRepositorio(); vm = AlarmaViewModel(repo) }

    private fun usuario(rol: String, remoteId: Long? = 9) =
        Usuario(nombre = "Pedro", correo = "pedro@demo.cl", claveHash = "h", direccion = "Calle 1", remoteId = remoteId, rol = rol)

    private val vecino = Vecino("Ana", "Calle 123", "Vecino", id = 4)

    @Test fun `la directiva cambia el rol y la lista se recarga con el aviso`() = runTest {
        repo.resultadoVecinos = ResultadoRemoto.Exito(listOf(Vecino("Ana", "Calle 123", "Delegado", 4)))
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, usuario("DIRECTIVA")); advanceUntilIdle()

        assertEquals(Triple(4L, RolUsuario.DELEGADO, 9L), repo.cambioRol)
        assertEquals("Delegado", vm.vecinos.value.vecinos.single().rol)
        assertTrue(vm.vecinos.value.desdeServidor)
        assertEquals("Rol de Ana actualizado a Delegado", vm.vecinos.value.aviso)
    }

    @Test fun `quien no es directiva no llega al servidor`() = runTest {
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, usuario("DELEGADO")); advanceUntilIdle()
        assertNull(repo.cambioRol)
        assertEquals("Solo la directiva puede cambiar roles", vm.vecinos.value.aviso)
    }

    @Test fun `sin sesion tampoco se cambia el rol`() = runTest {
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, null); advanceUntilIdle()
        assertNull(repo.cambioRol); assertNotNull(vm.vecinos.value.aviso)
    }

    @Test fun `una cuenta no sincronizada no puede cambiar roles`() = runTest {
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, usuario("DIRECTIVA", remoteId = null)); advanceUntilIdle()
        assertNull(repo.cambioRol)
        assertTrue(vm.vecinos.value.aviso!!.contains("sincronizada"))
    }

    @Test fun `un contacto de demostracion no se puede cambiar de rol`() = runTest {
        vm.cambiarRolVecino(Vecino("Carla", "Calle 1", "Vecina"), RolUsuario.DELEGADO, usuario("DIRECTIVA")); advanceUntilIdle()
        assertNull(repo.cambioRol)
        assertTrue(vm.vecinos.value.aviso!!.contains("demostración"))
    }

    @Test fun `el error del servidor se informa y la lista se mantiene`() = runTest {
        repo.resultadoRol = ResultadoRemoto.ErrorHttp(403, "Solo la directiva puede cambiar roles")
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, usuario("DIRECTIVA")); advanceUntilIdle()
        assertEquals("No se pudo cambiar el rol: Solo la directiva puede cambiar roles", vm.vecinos.value.aviso)
    }

    @Test fun `sin conexion se informa y se conserva la lista`() = runTest {
        repo.resultadoRol = ResultadoRemoto.SinConexion()
        repo.resultadoVecinos = ResultadoRemoto.SinConexion()
        vm.cambiarRolVecino(vecino, RolUsuario.DELEGADO, usuario("DIRECTIVA")); advanceUntilIdle()
        assertEquals("Sin conexión: no se pudo cambiar el rol", vm.vecinos.value.aviso)
        assertTrue(vm.vecinos.value.vecinos.isNotEmpty())
    }
}
