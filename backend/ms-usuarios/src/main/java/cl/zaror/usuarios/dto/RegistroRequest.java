package cl.zaror.usuarios.dto;

import cl.zaror.usuarios.model.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Lo que manda la app al registrarse. Las anotaciones validan antes de llegar al servicio.
// rol es opcional: si no viene queda VECINO. Al registrarse solo se puede elegir VECINO u OBSERVADOR;
// DELEGADO y DIRECTIVA los asigna la directiva con PATCH /api/usuarios/{id}/rol.
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es valido")
        String correo,

        @NotBlank(message = "La clave es obligatoria")
        @Size(min = 6, max = 60, message = "La clave debe tener entre 6 y 60 caracteres")
        String clave,

        @NotBlank(message = "La direccion es obligatoria")
        @Size(max = 150, message = "La direccion es muy larga")
        String direccion,

        RolUsuario rol
) {
    // Constructor corto para registros sin rol (queda VECINO)
    public RegistroRequest(String nombre, String correo, String clave, String direccion) {
        this(nombre, correo, clave, direccion, null);
    }
}
