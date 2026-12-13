package com.sastra.api.autorizaciones;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AutorizacionRepository extends JpaRepository<Autorizacion, Long> {

    List<Autorizacion> findByProyectoIdOrderByCreadoEnDesc(Long proyectoId);

    Optional<Autorizacion> findByIdAndProyectoId(Long id, Long proyectoId);

    long countByProyectoId(Long proyectoId);

    @Query("""
            select a from Autorizacion a
            where a.estado = :estado and a.fechaVencimiento < :hoy
            """)
    List<Autorizacion> findVencidas(@Param("estado") EstadoAutorizacion estado,
                                    @Param("hoy") LocalDate hoy);
}
