package com.sastra.api.autorizaciones;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class VencimientoJob {

    private static final Logger log = LoggerFactory.getLogger(VencimientoJob.class);

    private final AutorizacionService autorizacionService;

    public VencimientoJob(AutorizacionService autorizacionService) {
        this.autorizacionService = autorizacionService;
    }

    @Scheduled(cron = "0 0 1 * * *")
    public void ejecutar() {
        int vencidas = autorizacionService.marcarVencidasGlobal();
        if (vencidas > 0) {
            log.info("Se marcaron {} autorizaciones como VENCIDAS", vencidas);
        }
    }
}
