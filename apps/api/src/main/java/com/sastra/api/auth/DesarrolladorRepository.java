package com.sastra.api.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesarrolladorRepository extends JpaRepository<Desarrollador, Long> {

    Optional<Desarrollador> findByCorreoIgnoreCase(String correo);

    Optional<Desarrollador> findFirstByActivoTrueOrderByIdAsc();

    boolean existsByCorreoIgnoreCase(String correo);
}
