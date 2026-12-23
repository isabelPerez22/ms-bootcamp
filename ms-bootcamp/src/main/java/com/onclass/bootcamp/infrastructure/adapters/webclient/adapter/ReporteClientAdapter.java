package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.infrastructure.adapters.webclient.config.ReporteClientProperties;
import com.onclass.bootcamp.infrastructure.adapters.webclient.mapper.ReporteClientMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReporteClientAdapter implements ReporteClientPort {

    private static final String REPORTE_PATH = "/api/reportes/bootcamps/{id}";

    private final WebClient reporteWebClient;
    private final ReporteClientProperties properties;
    private final ReporteClientMapper reporteClientMapper;

    /**
     * Única excepción a "sin subscribe()": el registro responde sin esperar a ms-reporte, así que nadie más
     * se suscribe a este envío. Por eso su error se maneja aquí.
     */
    @Override
    public void enviarReporte(BootcampDetalle bootcamp) {
        enviar(bootcamp).subscribe(
                respuesta -> log.info("Reporte enviado del bootcamp con id {}", bootcamp.id()),
                error -> log.error("No se pudo enviar el reporte del bootcamp con id {}", bootcamp.id(), error));
    }

    private Mono<?> enviar(BootcampDetalle bootcamp) {
        return reporteWebClient.put()
                .uri(REPORTE_PATH, bootcamp.id())
                .bodyValue(reporteClientMapper.toRequest(bootcamp))
                .retrieve()
                .toBodilessEntity()
                .timeout(properties.timeout())
                .retryWhen(Retry.backoff(properties.reintentos(), properties.esperaInicial())
                        .filter(ReporteClientAdapter::esReintentable));
    }

    private static boolean esReintentable(Throwable error) {
        return error instanceof TimeoutException
                || error instanceof WebClientRequestException
                || error instanceof WebClientResponseException respuesta
                && respuesta.getStatusCode().is5xxServerError();
    }
}
