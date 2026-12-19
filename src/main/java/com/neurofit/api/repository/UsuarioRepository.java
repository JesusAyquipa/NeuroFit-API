package com.neurofit.api.repository;

import com.neurofit.api.model.Rol;
import com.neurofit.api.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    boolean existsByRol(Rol rol);
}
