package cl.zaror.usuarios.controller;

import cl.zaror.usuarios.dto.UsuarioResponse;
import cl.zaror.usuarios.exception.CorreoDuplicadoException;
import cl.zaror.usuarios.exception.PermisoDenegadoException;
import cl.zaror.usuarios.exception.UltimaDirectivaException;
import cl.zaror.usuarios.exception.VerificacionFallidaException;
import cl.zaror.usuarios.model.RolUsuario;
import cl.zaror.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @WebMvcTest levanta solo la capa web (controlador + manejador de errores).
// El servicio se reemplaza por un mock, asi se prueba la respuesta HTTP sin BD.
@WebMvcTest(UsuarioController.class)
@ActiveProfiles("test") // no carga los usuarios demo de DatosIniciales
class UsuarioControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    UsuarioService service;

    private static final UsuarioResponse ANA =
            new UsuarioResponse(1L, "Ana", "ana@zaror.cl", "Los Jazmines 425", RolUsuario.VECINO);

    @Test
    void registro_valido_responde201SinClaveYConRol() throws Exception {
        when(service.registrar(any())).thenReturn(ANA);

        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","correo":"ana@zaror.cl","clave":"secreta1","direccion":"Los Jazmines 425"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.rol").value("VECINO"))
                .andExpect(jsonPath("$.clave").doesNotExist());
    }

    @Test
    void registro_conCorreoInvalido_responde400ConDetalle() throws Exception {
        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","correo":"no-es-correo","clave":"secreta1","direccion":"Los Jazmines 425"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.correo").value("El correo no es valido"));

        verifyNoInteractions(service); // la validacion corta antes de llegar al servicio
    }

    @Test
    void registro_correoRepetido_responde409() throws Exception {
        when(service.registrar(any())).thenThrow(new CorreoDuplicadoException("ana@zaror.cl"));

        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","correo":"ana@zaror.cl","clave":"secreta1","direccion":"Los Jazmines 425"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registro_comoDirectiva_responde403() throws Exception {
        when(service.registrar(any())).thenThrow(new PermisoDenegadoException("El rol DIRECTIVA solo lo puede asignar la directiva"));

        mvc.perform(post("/api/usuarios/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","correo":"ana@zaror.cl","clave":"secreta1","direccion":"Los Jazmines 425","rol":"DIRECTIVA"}
                                """))
                .andExpect(status().isForbidden());
    }

    // ---------- Recuperar clave ----------

    @Test
    void recuperarClave_datosCorrectos_responde200() throws Exception {
        when(service.recuperarClave(any())).thenReturn(ANA);

        mvc.perform(post("/api/usuarios/recuperar-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@zaror.cl","direccion":"Los Jazmines 425","nuevaClave":"nueva123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("ana@zaror.cl"))
                .andExpect(jsonPath("$.claveHash").doesNotExist());
    }

    @Test
    void recuperarClave_claveCorta_responde400SinLlamarAlServicio() throws Exception {
        mvc.perform(post("/api/usuarios/recuperar-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@zaror.cl","direccion":"Los Jazmines 425","nuevaClave":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nuevaClave").value("La clave debe tener entre 6 y 60 caracteres"));

        verifyNoInteractions(service);
    }

    @Test
    void recuperarClave_direccionIncorrecta_responde401() throws Exception {
        when(service.recuperarClave(any())).thenThrow(new VerificacionFallidaException());

        mvc.perform(post("/api/usuarios/recuperar-clave")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@zaror.cl","direccion":"Otra calle 1","nuevaClave":"nueva123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    // ---------- Cambiar rol ----------

    @Test
    void cambiarRol_porDirectiva_responde200ConNuevoRol() throws Exception {
        when(service.cambiarRol(eq(1L), any()))
                .thenReturn(new UsuarioResponse(1L, "Ana", "ana@zaror.cl", "Los Jazmines 425", RolUsuario.DELEGADO));

        mvc.perform(patch("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"DELEGADO","solicitanteId":3}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DELEGADO"));
    }

    @Test
    void cambiarRol_sinPermiso_responde403() throws Exception {
        when(service.cambiarRol(eq(1L), any())).thenThrow(new PermisoDenegadoException("Solo la directiva puede cambiar roles"));

        mvc.perform(patch("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"DELEGADO","solicitanteId":2}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Solo la directiva puede cambiar roles"));
    }

    @Test
    void cambiarRol_ultimaDirectiva_responde409() throws Exception {
        when(service.cambiarRol(eq(3L), any())).thenThrow(new UltimaDirectivaException());

        mvc.perform(patch("/api/usuarios/3/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"VECINO","solicitanteId":3}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void cambiarRol_rolInexistente_responde400() throws Exception {
        mvc.perform(patch("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"ADMIN","solicitanteId":3}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void cambiarRol_sinSolicitante_responde400() throws Exception {
        mvc.perform(patch("/api/usuarios/1/rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rol":"DELEGADO"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.solicitanteId").value("El solicitante es obligatorio"));

        verifyNoInteractions(service);
    }
}
