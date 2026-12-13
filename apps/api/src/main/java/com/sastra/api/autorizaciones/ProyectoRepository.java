package com.sastra.api.autorizaciones;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProyectoRepository extends JpaRepository<Proyecto, Long> {

    @Query("""
            select distinct p from Proyecto p
            left join p.revisores r
            where p.propietario.id = :usuarioId
               or r.id = :usuarioId
               or p.propietario is null
            order by p.nombre
            """)
    List<Proyecto> findAccesibles(@Param("usuarioId") Long usuarioId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Proyecto p where p.id = :id")
    Optional<Proyecto> findByIdForUpdate(@Param("id") Long id);
}
