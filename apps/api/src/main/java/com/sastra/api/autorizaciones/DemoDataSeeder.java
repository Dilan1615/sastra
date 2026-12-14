package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.DesarrolladorRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true", matchIfMissing = false)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ProyectoRepository proyectoRepository;
    private final DesarrolladorRepository desarrolladorRepository;

    public DemoDataSeeder(ProyectoRepository proyectoRepository,
                          DesarrolladorRepository desarrolladorRepository) {
        this.proyectoRepository = proyectoRepository;
        this.desarrolladorRepository = desarrolladorRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (proyectoRepository.count() > 0) {
            return;
        }
        Optional<Desarrollador> propietario = desarrolladorRepository.findFirstByActivoTrueOrderByIdAsc();
        if (propietario.isEmpty()) {
            log.warn("No hay cuentas activas; no se crea el proyecto de demostración");
            return;
        }
        Proyecto demo = new Proyecto("Proyecto Demo SASTRA",
                "https://github.com/ejemplo/sastra-demo", "Java", propietario.get());
        proyectoRepository.save(demo);
        log.info("Proyecto de demostración creado con id {}", demo.getId());
    }
}
