package cl.zaror.usuarios.exception;

// Se transforma en respuesta 403 (el usuario existe, pero su rol no le permite la accion)
public class PermisoDenegadoException extends RuntimeException {
    public PermisoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
