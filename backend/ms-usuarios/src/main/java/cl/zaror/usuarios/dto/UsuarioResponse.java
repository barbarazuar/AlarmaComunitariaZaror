package cl.zaror.usuarios.dto;

import cl.zaror.usuarios.model.RolUsuario;
import cl.zaror.usuarios.model.Usuario;

// Lo que devuelve la API. No incluye la clave, ni siquiera el hash.
// rol sale como texto en el JSON: "VECINO", "DELEGADO", "DIRECTIVA" u "OBSERVADOR".
public record UsuarioResponse(Long id, String nombre, String correo, String direccion, RolUsuario rol) {

    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getDireccion(), u.getRol());
    }
}
