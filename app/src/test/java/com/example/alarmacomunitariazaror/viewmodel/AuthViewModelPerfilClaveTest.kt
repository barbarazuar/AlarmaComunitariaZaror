package com.example.alarmacomunitariazaror.viewmodel

import com.example.alarmacomunitariazaror.data.repository.ResultadoAuth
import com.example.alarmacomunitariazaror.model.RolUsuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Estados de perfil, recuperacion de clave y permisos por rol en AuthViewModel.
@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelPerfilClaveTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeRepositorio()
    private val vm = AuthViewModel(repo)

    private fun conSesion(rol: String = "VECINO") {
        repo.auth = ResultadoAuth.Exito(repo.usuario.copy(rol = rol), true)
        vm.onLoginCorreo("ana@demo.cl"); vm.onLoginClave("secreta1")
        vm.iniciarSesion()
    }

    // ---------------- rol y permisos

    @Test fun `sin sesion el rol es VECINO`() = runTest {
        assertEquals(RolUsuario.VECINO, vm.rol.value)
        assertTrue(vm.puedeActivarAlarmas()); assertFalse(vm.puedeMarcarAtendida()); assertFalse(vm.puedeGestionarRoles())
    }

    @Test fun `el rol de la sesion define los permisos`() = runTest {
        conSesion("DIRECTIVA"); advanceUntilIdle()
        assertEquals(RolUsuario.DIRECTIVA, vm.rol.value)
        assertTrue(vm.puedeMarcarAtendida()); assertTrue(vm.puedeGestionarRoles())
        assertTrue(vm.puedeModificarAlerta("Otra Persona"))
    }

    @Test fun `el observador no activa alarmas ni modifica alertas`() = runTest {
        conSesion("OBSERVADOR"); advanceUntilIdle()
        assertFalse(vm.puedeActivarAlarmas())
        assertFalse(vm.puedeModificarAlerta("Ana"))
    }

    @Test fun `el vecino solo modifica sus propias alertas`() = runTest {
        conSesion("VECINO"); advanceUntilIdle()
        assertTrue(vm.puedeModificarAlerta("ana"))
        assertFalse(vm.puedeModificarAlerta("Pedro"))
    }

    @Test fun `cerrar sesion vuelve al rol por defecto`() = runTest {
        conSesion("DELEGADO"); advanceUntilIdle()
        assertTrue(vm.puedeMarcarAtendida())
        vm.cerrarSesion(); advanceUntilIdle()
        assertEquals(RolUsuario.VECINO, vm.rol.value)
    }

    @Test fun `el rol elegido en el registro viaja al repositorio`() = runTest {
        vm.onRegNombre("Ana Perez"); vm.onRegCorreo("ana@demo.cl"); vm.onRegClave("secreta1")
        vm.onRegConfirmar("secreta1"); vm.onRegDireccion("Calle 123"); vm.onRegTerminos(true)
        vm.onRegRol(RolUsuario.OBSERVADOR)
        vm.registrar(); advanceUntilIdle()
        assertEquals(RolUsuario.OBSERVADOR, repo.rolRegistrado)
    }

    // ---------------- perfil

    @Test fun `perfil sin sesion informa el error y no llama al repositorio`() = runTest {
        vm.actualizarPerfil("Ana Nueva", "Pasaje 9"); advanceUntilIdle()
        assertNotNull(vm.perfil.value.mensajeError); assertNull(repo.ultimoPerfil)
    }

    @Test fun `perfil invalido muestra el error de validacion`() = runTest {
        conSesion(); advanceUntilIdle()
        vm.actualizarPerfil("", "Pasaje 9"); advanceUntilIdle()
        assertNotNull(vm.perfil.value.mensajeError); assertNull(repo.ultimoPerfil)
        vm.actualizarPerfil("Ana Nueva", ""); advanceUntilIdle()
        assertNotNull(vm.perfil.value.mensajeError); assertNull(repo.ultimoPerfil)
    }

    @Test fun `perfil valido pasa por cargando y actualiza la sesion`() = runTest {
        conSesion(); advanceUntilIdle(); repo.demora = 100
        vm.actualizarPerfil("Ana Nueva", "Pasaje 9"); runCurrent()
        assertTrue(vm.perfil.value.cargando)
        advanceUntilIdle()
        assertFalse(vm.perfil.value.cargando)
        assertEquals("Perfil actualizado", vm.perfil.value.mensajeExito)
        assertEquals("Ana Nueva", vm.usuario.value?.nombre)
        assertEquals("Pasaje 9", vm.usuario.value?.direccion)
    }

    @Test fun `perfil guardado sin conexion lo avisa`() = runTest {
        conSesion(); advanceUntilIdle()
        repo.perfilAuth = ResultadoAuth.Exito(repo.usuario, false)
        vm.actualizarPerfil("Ana Nueva", "Pasaje 9"); advanceUntilIdle()
        assertEquals("Perfil actualizado solo en este teléfono", vm.perfil.value.mensajeExito)
    }

    @Test fun `error del servidor al guardar el perfil se muestra y conserva la sesion`() = runTest {
        conSesion(); advanceUntilIdle()
        repo.perfilAuth = ResultadoAuth.Error("Usuario no encontrado")
        vm.actualizarPerfil("Ana Nueva", "Pasaje 9"); advanceUntilIdle()
        assertEquals("Usuario no encontrado", vm.perfil.value.mensajeError)
        assertEquals("Ana", vm.usuario.value?.nombre)
    }

    @Test fun `un resultado inesperado del perfil muestra un error generico y consumir lo limpia`() = runTest {
        conSesion(); advanceUntilIdle()
        repo.perfilAuth = ResultadoAuth.CredencialesInvalidas
        vm.actualizarPerfil("Ana Nueva", "Pasaje 9"); advanceUntilIdle()
        assertNotNull(vm.perfil.value.mensajeError)
        vm.perfilConsumido()
        assertNull(vm.perfil.value.mensajeError); assertNull(vm.perfil.value.mensajeExito)
    }

    // ---------------- recuperar clave

    @Test fun `recuperar clave invalida no llama al servidor`() = runTest {
        vm.recuperarClave("no-es-correo", "Calle 123", "nueva123"); advanceUntilIdle()
        assertNotNull(vm.recuperar.value.mensajeError)
        vm.recuperarClave("ana@demo.cl", "", "nueva123"); advanceUntilIdle()
        assertNotNull(vm.recuperar.value.mensajeError)
        vm.recuperarClave("ana@demo.cl", "Calle 123", "123"); advanceUntilIdle()
        assertNotNull(vm.recuperar.value.mensajeError)
        assertEquals(0, repo.recuperaciones)
    }

    @Test fun `recuperar clave exitosa pasa por cargando y marca recuperada`() = runTest {
        repo.demora = 100
        vm.recuperarClave("ana@demo.cl", "Calle 123", "nueva123"); runCurrent()
        assertTrue(vm.recuperar.value.cargando)
        advanceUntilIdle()
        assertTrue(vm.recuperar.value.recuperada); assertNotNull(vm.recuperar.value.mensajeExito)
        assertFalse(vm.recuperar.value.cargando); assertEquals(1, repo.recuperaciones)
    }

    @Test fun `direccion incorrecta se explica con un mensaje claro`() = runTest {
        repo.recuperacion = ResultadoAuth.CredencialesInvalidas
        vm.recuperarClave("ana@demo.cl", "Otra 1", "nueva123"); advanceUntilIdle()
        assertFalse(vm.recuperar.value.recuperada)
        assertEquals("La dirección no coincide con la registrada para ese correo", vm.recuperar.value.mensajeError)
    }

    @Test fun `error del servidor al recuperar se muestra y consumir limpia el estado`() = runTest {
        repo.recuperacion = ResultadoAuth.Error("Sin conexión: necesitas conexión")
        vm.recuperarClave("ana@demo.cl", "Calle 123", "nueva123"); advanceUntilIdle()
        assertEquals("Sin conexión: necesitas conexión", vm.recuperar.value.mensajeError)
        vm.recuperarConsumido()
        assertNull(vm.recuperar.value.mensajeError); assertFalse(vm.recuperar.value.recuperada)
    }

    @Test fun `un resultado inesperado al recuperar muestra un error generico`() = runTest {
        repo.recuperacion = ResultadoAuth.CorreoDuplicado
        vm.recuperarClave("ana@demo.cl", "Calle 123", "nueva123"); advanceUntilIdle()
        assertNotNull(vm.recuperar.value.mensajeError); assertFalse(vm.recuperar.value.recuperada)
    }
}
