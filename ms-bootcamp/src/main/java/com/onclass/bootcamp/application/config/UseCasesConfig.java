package com.onclass.bootcamp.application.config;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import com.onclass.bootcamp.domain.usecase.BootcampUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public BootcampServicePort bootcampServicePort(BootcampPersistencePort bootcampPersistencePort,
                                                   CapacidadClientPort capacidadClientPort,
                                                   TransaccionPort transaccionPort,
                                                   ReporteClientPort reporteClientPort) {
        return new BootcampUseCase(bootcampPersistencePort, capacidadClientPort, transaccionPort, reporteClientPort);
    }
}
