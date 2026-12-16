package cl.zaror.usuarios.exception;

// Se transforma en respuesta 409: la junta no puede quedar sin nadie que administre los roles
public class UltimaDirectivaException extends RuntimeException {
    public UltimaDirectivaException() {
        super("No se puede quitar el rol DIRECTIVA al ultimo administrador de la junta");
    }
}
