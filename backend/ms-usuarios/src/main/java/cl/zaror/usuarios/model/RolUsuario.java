package cl.zaror.usuarios.model;

// Los 4 roles de la junta de vecinos. Cada rol sabe que privilegios tiene,
// asi la regla vive en un solo lugar y el servicio (o la app) solo pregunta.
public enum RolUsuario {

    // Activa alarmas, ve el historial y edita/elimina sus propias alertas
    VECINO(true, false, false, false),

    // Todo lo de Vecino + marca alertas como atendidas (PATCH /estado)
    DELEGADO(true, true, false, false),

    // Administrador de la junta: gestiona roles de vecinos y cualquier alerta
    DIRECTIVA(true, true, true, true),

    // Monitoreo: solo consulta alertas, clima y vecinos
    OBSERVADOR(false, false, false, false);

    private final boolean puedeActivarAlarmas;
    private final boolean puedeMarcarAtendida;
    private final boolean puedeGestionarCualquierAlerta;
    private final boolean puedeGestionarRoles;

    RolUsuario(boolean puedeActivarAlarmas, boolean puedeMarcarAtendida,
               boolean puedeGestionarCualquierAlerta, boolean puedeGestionarRoles) {
        this.puedeActivarAlarmas = puedeActivarAlarmas;
        this.puedeMarcarAtendida = puedeMarcarAtendida;
        this.puedeGestionarCualquierAlerta = puedeGestionarCualquierAlerta;
        this.puedeGestionarRoles = puedeGestionarRoles;
    }

    public boolean puedeActivarAlarmas() { return puedeActivarAlarmas; }
    public boolean puedeMarcarAtendida() { return puedeMarcarAtendida; }
    public boolean puedeGestionarCualquierAlerta() { return puedeGestionarCualquierAlerta; }
    public boolean puedeGestionarRoles() { return puedeGestionarRoles; }
    public boolean esSoloLectura() { return !puedeActivarAlarmas; }
}
