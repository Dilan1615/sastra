package com.sastra.api.autorizaciones;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AutorizacionRamaRepository extends JpaRepository<AutorizacionRama, Long> {

    List<AutorizacionRama> findByAutorizacionIdOrderByRama(Long autorizacionId);

    @Query("""
            select r from AutorizacionRama r
            join r.autorizacion a
            where r.proyectoId = :proyectoId
              and r.activa = true
              and a.estado = :estado
              and a.fechaVencimiento >= :hoy
            """)
    List<AutorizacionRama> findVigentes(@Param("proyectoId") Long proyectoId,
                                        @Param("estado") EstadoAutorizacion estado,
                                        @Param("hoy") LocalDate hoy);
}
