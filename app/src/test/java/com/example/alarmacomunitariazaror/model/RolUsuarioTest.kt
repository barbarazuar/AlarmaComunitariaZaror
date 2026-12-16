package com.example.alarmacomunitariazaror.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RolUsuarioTest {

    @Test
    fun `los cuatro roles tienen privilegios diferenciados`() {
        assertEquals(4, RolUsuario.entries.size)

        // Vecino: activa alarmas pero no atiende ni administra
        assertTrue(RolUsuario.VECINO.puedeActivarAlarmas)
        assertFalse(RolUsuario.VECINO.puedeMarcarAtendida)
        assertFalse(RolUsuario.VECINO.puedeGestionarCualquierAlerta)
        assertFalse(RolUsuario.VECINO.puedeGestionarRoles)
        assertFalse(RolUsuario.VECINO.esSoloLectura())

        // Delegado: marca atendidas pero no gestiona roles ni alertas ajenas
        assertTrue(RolUsuario.DELEGADO.puedeActivarAlarmas)
        assertTrue(RolUsuario.DELEGADO.puedeMarcarAtendida)
        assertFalse(RolUsuario.DELEGADO.puedeGestionarCualquierAlerta)
        assertFalse(RolUsuario.DELEGADO.puedeGestionarRoles)

        // Directiva: todos los privilegios
        assertTrue(RolUsuario.DIRECTIVA.puedeActivarAlarmas)
        assertTrue(RolUsuario.DIRECTIVA.puedeMarcarAtendida)
        assertTrue(RolUsuario.DIRECTIVA.puedeGestionarCualquierAlerta)
        assertTrue(RolUsuario.DIRECTIVA.puedeGestionarRoles)

        // Observador: solo lectura
        assertFalse(RolUsuario.OBSERVADOR.puedeActivarAlarmas)
        assertFalse(RolUsuario.OBSERVADOR.puedeMarcarAtendida)
        assertFalse(RolUsuario.OBSERVADOR.puedeGestionarCualquierAlerta)
        assertFalse(RolUsuario.OBSERVADOR.puedeGestionarRoles)
        assertTrue(RolUsuario.OBSERVADOR.esSoloLectura())
    }

    @Test
    fun `cada rol describe su resumen polimorfico`() {
        assertTrue(RolUsuario.entries.all { it.resumenPrivilegios().isNotBlank() && it.etiqueta.isNotBlank() })
    }

    @Test
    fun `modificacion de alertas respeta autoria y rol`() {
        assertTrue(RolUsuario.VECINO.puedeModificarAlerta("Ana", "ana"))
        assertFalse(RolUsuario.VECINO.puedeModificarAlerta("Pedro", "Ana"))

        assertTrue(RolUsuario.DELEGADO.puedeModificarAlerta("Ana", "Ana"))
        assertFalse(RolUsuario.DELEGADO.puedeModificarAlerta("Pedro", "Ana"))

        assertTrue(RolUsuario.DIRECTIVA.puedeModificarAlerta("Pedro", "Ana"))

        assertFalse(RolUsuario.OBSERVADOR.puedeModificarAlerta("Ana", "Ana"))
    }

    @Test
    fun `desde resuelve texto insensible a mayusculas y usa VECINO por defecto`() {
        assertEquals(RolUsuario.DIRECTIVA, RolUsuario.desde("directiva"))
        assertEquals(RolUsuario.DELEGADO, RolUsuario.desde(" DELEGADO "))
        assertEquals(RolUsuario.OBSERVADOR, RolUsuario.desde("Observador"))
        assertEquals(RolUsuario.VECINO, RolUsuario.desde(null))
        assertEquals(RolUsuario.VECINO, RolUsuario.desde("DESCONOCIDO"))
    }

    @Test
    fun `auto registro solo incluye VECINO y OBSERVADOR`() {
        assertEquals(listOf(RolUsuario.VECINO, RolUsuario.OBSERVADOR), RolUsuario.rolesAutoRegistro)
    }
}
