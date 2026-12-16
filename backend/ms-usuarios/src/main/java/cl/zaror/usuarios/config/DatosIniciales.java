package cl.zaror.usuarios.config;

import cl.zaror.usuarios.model.RolUsuario;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

// Precarga un usuario demo por rol para probar rapido los privilegios en la defensa.
// Todos usan la clave "zaror123". @Profile("!test") evita que se carguen al correr las pruebas.
@Configuration
@Profile("!test")
public class DatosIniciales {

    static final String CLAVE_DEMO = "zaror123";

    @Bean
    CommandLineRunner cargarUsuarios(UsuarioRepository repo, PasswordEncoder encoder) {
        return args -> {
            crearSiNoExiste(repo, encoder, "Vecino Demo", "vecino@zaror.cl", "Los Aromos 112", RolUsuario.VECINO);
            crearSiNoExiste(repo, encoder, "Delegado Demo", "delegado@zaror.cl", "Los Jazmines 425", RolUsuario.DELEGADO);
            crearSiNoExiste(repo, encoder, "Directiva Demo", "directiva@zaror.cl", "Sede Junta Vecinal 1", RolUsuario.DIRECTIVA);
            crearSiNoExiste(repo, encoder, "Observador Demo", "observador@zaror.cl", "Las Acacias 78", RolUsuario.OBSERVADOR);
        };
    }

    // Revisa correo por correo, asi no se duplican si la BD ya tenia datos
    private void crearSiNoExiste(UsuarioRepository repo, PasswordEncoder encoder,
                                 String nombre, String correo, String direccion, RolUsuario rol) {
        if (repo.existsByCorreoIgnoreCase(correo)) return;
        repo.save(new Usuario(nombre, correo, encoder.encode(CLAVE_DEMO), direccion, rol));
    }
}
