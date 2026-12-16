package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.LoginRequest;
import cl.zaror.usuarios.dto.ActualizarUsuarioRequest;
import cl.zaror.usuarios.dto.CambiarRolRequest;
import cl.zaror.usuarios.dto.RecuperarClaveRequest;
import cl.zaror.usuarios.dto.RegistroRequest;
import cl.zaror.usuarios.dto.UsuarioResponse;
import cl.zaror.usuarios.exception.CorreoDuplicadoException;
import cl.zaror.usuarios.exception.CredencialesInvalidasException;
import cl.zaror.usuarios.exception.PermisoDenegadoException;
import cl.zaror.usuarios.exception.RecursoNoEncontradoException;
import cl.zaror.usuarios.exception.UltimaDirectivaException;
import cl.zaror.usuarios.exception.VerificacionFallidaException;
import cl.zaror.usuarios.model.RolUsuario;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Prueba unitaria del servicio: se mockean el repositorio (la BD) y el encoder,
// asi solo se prueba la logica de negocio, sin base de datos real.
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    UsuarioRepository repo;

    @Mock
    PasswordEncoder encoder;

    @InjectMocks
    UsuarioService service;

    @Test
    void registrar_guardaCorreoEnMinusculaYClaveHasheada() {
        when(repo.existsByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(false);
        when(encoder.encode("secreta1")).thenReturn("HASH");
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(1L); // simula que la BD asigno el id
            return u;
        });

        UsuarioResponse res = service.registrar(
                new RegistroRequest(" Ana Perez ", "ANA@zaror.cl", "secreta1", "Los Jazmines 425"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repo).save(captor.capture());
        assertEquals("ana@zaror.cl", captor.getValue().getCorreo());
        assertEquals("HASH", captor.getValue().getClaveHash()); // nunca la clave en texto plano
        assertEquals(1L, res.id());
        assertEquals("Ana Perez", res.nombre());
    }

    @Test
    void registrar_conCorreoRepetido_lanzaConflicto() {
        when(repo.existsByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(true);

        assertThrows(CorreoDuplicadoException.class, () -> service.registrar(
                new RegistroRequest("Ana", "ana@zaror.cl", "secreta1", "Los Jazmines 425")));
        verify(repo, never()).save(any());
    }

    @Test
    void login_conClaveCorrecta_devuelveUsuario() {
        Usuario u = new Usuario("Ana", "ana@zaror.cl", "HASH", "Los Jazmines 425");
        u.setId(5L);
        when(repo.findByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(Optional.of(u));
        when(encoder.matches("secreta1", "HASH")).thenReturn(true);

        UsuarioResponse res = service.login(new LoginRequest("ana@zaror.cl", "secreta1"));

        assertEquals(5L, res.id());
    }

    @Test
    void login_conClaveIncorrecta_lanzaCredencialesInvalidas() {
        Usuario u = new Usuario("Ana", "ana@zaror.cl", "HASH", "Los Jazmines 425");
        when(repo.findByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(Optional.of(u));
        when(encoder.matches("mala", "HASH")).thenReturn(false);

        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("ana@zaror.cl", "mala")));
    }

    @Test
    void login_conCorreoInexistente_lanzaCredencialesInvalidas() {
        when(repo.findByCorreoIgnoreCase("nadie@zaror.cl")).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("nadie@zaror.cl", "x")));
    }

    @Test
    void eliminar_idInexistente_lanza404() {
        when(repo.existsById(99L)).thenReturn(false);

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminar(99L));
        verify(repo, never()).deleteById(any());
    }

    @Test void listar_yBuscar_devuelvenDatosPublicos() {
        Usuario u = new Usuario("Ana", "ana@demo.cl", "HASH", "Calle 123"); u.setId(7L);
        when(repo.findAll()).thenReturn(List.of(u));
        when(repo.findById(7L)).thenReturn(Optional.of(u));
        assertEquals(1, service.listar().size());
        assertEquals("ana@demo.cl", service.buscarPorId(7L).correo());
        assertEquals(7L, service.buscarPorId(7L).id());
    }

    @Test void buscarYActualizar_inexistentes_noGuardan() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorId(99L));
        assertThrows(RecursoNoEncontradoException.class, () -> service.actualizar(99L, new ActualizarUsuarioRequest("Ana", "Calle 123")));
        verify(repo, never()).save(any());
    }

    @Test void actualizar_limpiaCampos_yConservaCorreoYHash() {
        Usuario u = new Usuario("Ana", "ana@demo.cl", "HASH", "Calle 123"); u.setId(7L);
        when(repo.findById(7L)).thenReturn(Optional.of(u)); when(repo.save(u)).thenReturn(u);
        UsuarioResponse r = service.actualizar(7L, new ActualizarUsuarioRequest(" Ana Perez ", " Calle 456 "));
        assertEquals("Ana Perez", r.nombre()); assertEquals("Calle 456", r.direccion());
        assertEquals("ana@demo.cl", r.correo()); assertEquals("HASH", u.getClaveHash());
    }

    @Test void eliminar_existente_borraSoloEseId() {
        when(repo.existsById(7L)).thenReturn(true);
        service.eliminar(7L); verify(repo).deleteById(7L);
    }

    // ---------- Roles en el registro ----------

    @Test
    void registrar_sinRol_quedaComoVecino() {
        when(repo.existsByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(false);
        when(encoder.encode("secreta1")).thenReturn("HASH");
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.registrar(
                new RegistroRequest("Ana", "ana@zaror.cl", "secreta1", "Los Jazmines 425"));

        assertEquals(RolUsuario.VECINO, res.rol());
    }

    @Test
    void registrar_comoObservador_guardaEseRol() {
        when(repo.existsByCorreoIgnoreCase("obs@zaror.cl")).thenReturn(false);
        when(encoder.encode("secreta1")).thenReturn("HASH");
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse res = service.registrar(
                new RegistroRequest("Obs", "obs@zaror.cl", "secreta1", "Las Acacias 78", RolUsuario.OBSERVADOR));

        assertEquals(RolUsuario.OBSERVADOR, res.rol());
    }

    @Test
    void registrar_comoDirectivaODelegado_lanzaPermisoDenegado() {
        when(repo.existsByCorreoIgnoreCase(any())).thenReturn(false);

        assertThrows(PermisoDenegadoException.class, () -> service.registrar(
                new RegistroRequest("Ana", "ana@zaror.cl", "secreta1", "Calle 1", RolUsuario.DIRECTIVA)));
        assertThrows(PermisoDenegadoException.class, () -> service.registrar(
                new RegistroRequest("Ana", "ana@zaror.cl", "secreta1", "Calle 1", RolUsuario.DELEGADO)));
        verify(repo, never()).save(any());
    }

    // ---------- Recuperar clave ----------

    @Test
    void recuperarClave_datosCorrectos_guardaNuevoHash() {
        Usuario u = new Usuario("Ana", "ana@zaror.cl", "HASH_VIEJO", "Los Jazmines 425"); u.setId(5L);
        when(repo.findByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(Optional.of(u));
        when(encoder.encode("nueva123")).thenReturn("HASH_NUEVO");
        when(repo.save(u)).thenReturn(u);

        // la direccion se compara sin importar mayusculas ni espacios extra
        UsuarioResponse res = service.recuperarClave(
                new RecuperarClaveRequest(" ana@zaror.cl ", "  los jazmines   425 ", "nueva123"));

        assertEquals("HASH_NUEVO", u.getClaveHash()); // nunca la clave en texto plano
        assertEquals(5L, res.id());
        verify(repo).save(u);
    }

    @Test
    void recuperarClave_direccionIncorrecta_lanzaVerificacionFallida() {
        Usuario u = new Usuario("Ana", "ana@zaror.cl", "HASH_VIEJO", "Los Jazmines 425");
        when(repo.findByCorreoIgnoreCase("ana@zaror.cl")).thenReturn(Optional.of(u));

        assertThrows(VerificacionFallidaException.class, () -> service.recuperarClave(
                new RecuperarClaveRequest("ana@zaror.cl", "Otra calle 1", "nueva123")));
        assertEquals("HASH_VIEJO", u.getClaveHash());
        verify(repo, never()).save(any());
    }

    @Test
    void recuperarClave_correoInexistente_lanzaVerificacionFallida() {
        when(repo.findByCorreoIgnoreCase("nadie@zaror.cl")).thenReturn(Optional.empty());

        assertThrows(VerificacionFallidaException.class, () -> service.recuperarClave(
                new RecuperarClaveRequest("nadie@zaror.cl", "Calle 1", "nueva123")));
        verify(encoder, never()).encode(any());
    }

    // ---------- Cambiar rol ----------

    private Usuario usuario(long id, RolUsuario rol) {
        Usuario u = new Usuario("U" + id, "u" + id + "@zaror.cl", "HASH", "Calle " + id, rol);
        u.setId(id);
        return u;
    }

    @Test
    void cambiarRol_porDirectiva_actualizaRol() {
        Usuario directiva = usuario(1L, RolUsuario.DIRECTIVA);
        Usuario vecino = usuario(2L, RolUsuario.VECINO);
        when(repo.findById(1L)).thenReturn(Optional.of(directiva));
        when(repo.findById(2L)).thenReturn(Optional.of(vecino));
        when(repo.save(vecino)).thenReturn(vecino);

        UsuarioResponse res = service.cambiarRol(2L, new CambiarRolRequest(RolUsuario.DELEGADO, 1L));

        assertEquals(RolUsuario.DELEGADO, res.rol());
        assertEquals(RolUsuario.DELEGADO, vecino.getRol());
    }

    @Test
    void cambiarRol_solicitanteNoDirectiva_lanzaPermisoDenegado() {
        when(repo.findById(2L)).thenReturn(Optional.of(usuario(2L, RolUsuario.DELEGADO)));

        assertThrows(PermisoDenegadoException.class,
                () -> service.cambiarRol(4L, new CambiarRolRequest(RolUsuario.DIRECTIVA, 2L)));
        verify(repo, never()).save(any());
    }

    @Test
    void cambiarRol_solicitanteInexistente_lanzaPermisoDenegado() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(PermisoDenegadoException.class,
                () -> service.cambiarRol(2L, new CambiarRolRequest(RolUsuario.VECINO, 99L)));
    }

    @Test
    void cambiarRol_usuarioInexistente_lanza404() {
        when(repo.findById(1L)).thenReturn(Optional.of(usuario(1L, RolUsuario.DIRECTIVA)));
        when(repo.findById(50L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> service.cambiarRol(50L, new CambiarRolRequest(RolUsuario.VECINO, 1L)));
    }

    @Test
    void cambiarRol_quitarUltimaDirectiva_lanzaConflicto() {
        Usuario directiva = usuario(1L, RolUsuario.DIRECTIVA);
        when(repo.findById(1L)).thenReturn(Optional.of(directiva));
        when(repo.countByRol(RolUsuario.DIRECTIVA)).thenReturn(1L);

        assertThrows(UltimaDirectivaException.class,
                () -> service.cambiarRol(1L, new CambiarRolRequest(RolUsuario.VECINO, 1L)));
        assertEquals(RolUsuario.DIRECTIVA, directiva.getRol());
        verify(repo, never()).save(any());
    }

    @Test
    void cambiarRol_quitarDirectivaHabiendoOtra_permiteCambio() {
        Usuario directiva1 = usuario(1L, RolUsuario.DIRECTIVA);
        Usuario directiva2 = usuario(2L, RolUsuario.DIRECTIVA);
        when(repo.findById(1L)).thenReturn(Optional.of(directiva1));
        when(repo.findById(2L)).thenReturn(Optional.of(directiva2));
        when(repo.countByRol(RolUsuario.DIRECTIVA)).thenReturn(2L);
        when(repo.save(directiva2)).thenReturn(directiva2);

        UsuarioResponse res = service.cambiarRol(2L, new CambiarRolRequest(RolUsuario.OBSERVADOR, 1L));

        assertEquals(RolUsuario.OBSERVADOR, res.rol());
    }

    // ---------- Privilegios de cada rol (enum) ----------

    @Test
    void privilegios_deCadaRol_sonDiferenciados() {
        assertTrue(RolUsuario.VECINO.puedeActivarAlarmas());
        assertFalse(RolUsuario.VECINO.puedeMarcarAtendida());

        assertTrue(RolUsuario.DELEGADO.puedeMarcarAtendida());
        assertFalse(RolUsuario.DELEGADO.puedeGestionarRoles());

        assertTrue(RolUsuario.DIRECTIVA.puedeGestionarRoles());
        assertTrue(RolUsuario.DIRECTIVA.puedeGestionarCualquierAlerta());

        assertTrue(RolUsuario.OBSERVADOR.esSoloLectura());
        assertFalse(RolUsuario.VECINO.esSoloLectura());
    }
}
