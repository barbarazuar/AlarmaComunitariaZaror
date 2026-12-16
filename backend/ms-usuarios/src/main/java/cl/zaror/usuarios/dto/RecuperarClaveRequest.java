package cl.zaror.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Body de POST /api/usuarios/recuperar-clave.
// La direccion registrada sirve como dato de verificacion: solo quien la conoce puede cambiar la clave.
public record RecuperarClaveRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es valido")
        String correo,

        @NotBlank(message = "La direccion es obligatoria")
        String direccion,

        @NotBlank(message = "La nueva clave es obligatoria")
        @Size(min = 6, max = 60, message = "La clave debe tener entre 6 y 60 caracteres")
        String nuevaClave
) {
}
