package cl.zaror.usuarios.exception;

// Se transforma en respuesta 401. Mismo mensaje si el correo no existe o la direccion no coincide,
// asi nadie puede averiguar que correos estan registrados.
public class VerificacionFallidaException extends RuntimeException {
    public VerificacionFallidaException() {
        super("El correo y la direccion no coinciden con una cuenta registrada");
    }
}
