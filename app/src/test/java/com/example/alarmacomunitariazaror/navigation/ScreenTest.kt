package com.example.alarmacomunitariazaror.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTest {

    private val screens = listOf(
        Screen.Login,
        Screen.Registro,
        Screen.RecuperarClave,
        Screen.Panel,
        Screen.Perfil,
        Screen.Historial,
        Screen.Vecinos
    )

    @Test
    fun `cada pantalla tiene una ruta unica`() {
        val routes = screens.map { it.route }

        assertEquals(routes.size, routes.distinct().size)
    }

    @Test
    fun `las rutas coinciden con los destinos esperados`() {
        assertEquals("login", Screen.Login.route)
        assertEquals("registro", Screen.Registro.route)
        assertEquals("recuperar_clave", Screen.RecuperarClave.route)
        assertEquals("panel", Screen.Panel.route)
        assertEquals("perfil", Screen.Perfil.route)
        assertEquals("historial", Screen.Historial.route)
        assertEquals("vecinos", Screen.Vecinos.route)
    }

    @Test
    fun `todas las pantallas tienen titulo visible`() {
        assertTrue(screens.all { it.titulo.isNotBlank() })
    }
}
