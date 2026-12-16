package cl.zaror.usuarios.dto;

import cl.zaror.usuarios.model.RolUsuario;
import jakarta.validation.constraints.NotNull;

// Body de PATCH /api/usuarios/{id}/rol, ej: {"rol": "DELEGADO", "solicitanteId": 3}
// solicitanteId es el usuario conectado en la app; debe ser DIRECTIVA.
public record CambiarRolRequest(
        @NotNull(message = "El rol es obligatorio (VECINO, DELEGADO, DIRECTIVA u OBSERVADOR)")
        RolUsuario rol,

        @NotNull(message = "El solicitante es obligatorio")
        Long solicitanteId
) {
}
