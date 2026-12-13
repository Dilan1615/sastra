package com.sastra.api.autorizaciones;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final ProyectoRepository proyectoRepository;

    public DemoDataSeeder(ProyectoRepository proyectoRepository) {
        this.proyectoRepository = proyectoRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (proyectoRepository.count() > 0) {
            return;
        }
        Proyecto demo = new Proyecto("Proyecto Demo SASTRA",
                "https://github.com/ejemplo/sastra-demo", "Java");
        proyectoRepository.save(demo);
        log.info("Proyecto de demostración creado con id {}", demo.getId());
    }
}
