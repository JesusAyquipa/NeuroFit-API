package com.neurofit.api.config;

import com.neurofit.api.model.Rol;
import com.neurofit.api.model.Usuario;
import com.neurofit.api.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea el primer administrador a partir de ADMIN_EMAIL y ADMIN_PASSWORD si todavía no existe ninguno.
 * No hay credenciales por defecto en el código: sin esas variables no se crea ningún usuario.
 * Si ya existe un administrador no modifica nada (cambiar la variable no cambia la contraseña).
 */
@Component
@Profile("!test")
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private static final int MIN_PASSWORD = 12;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String correo;
    private final String password;

    public AdminSeeder(UsuarioRepository repository, PasswordEncoder passwordEncoder,
                       @Value("${neurofit.admin.email:}") String correo,
                       @Value("${neurofit.admin.password:}") String password) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.correo = correo.trim();
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (repository.existsByRol(Rol.ADMIN)) {
            return;
        }
        if (correo.isEmpty() || password.isEmpty()) {
            log.warn("No hay ningún administrador. Define ADMIN_EMAIL y ADMIN_PASSWORD (ver .env.example) y reinicia la API.");
            return;
        }
        if (password.length() < MIN_PASSWORD) {
            throw new IllegalStateException("ADMIN_PASSWORD debe tener al menos " + MIN_PASSWORD + " caracteres");
        }
        repository.save(new Usuario(correo, passwordEncoder.encode(password), Rol.ADMIN));
        log.info("Administrador inicial creado: {}", correo);
    }
}
