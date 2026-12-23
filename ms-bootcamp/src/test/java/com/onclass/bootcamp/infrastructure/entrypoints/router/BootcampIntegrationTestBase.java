package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.TestcontainersConfiguration;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import mockwebserver3.Dispatcher;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Contexto completo con MySQL en Testcontainers y ms-capacidad y ms-reporte simulados, con las tablas limpias en cada test. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
abstract class BootcampIntegrationTestBase {

    protected static final String DESCRIPCION = "Descripción";
    protected static final LocalDate FECHA = LocalDate.of(2027, 2, 1);
    protected static final int SEMANAS = 12;
    /** Corto para no esperar los 5 s de producción. */
    private static final String TIMEOUT_ELIMINACION = "1s";
    /** Corta para que los reintentos a ms-reporte terminen pronto. */
    private static final String ESPERA_INICIAL_REPORTE = "10ms";

    protected static MockWebServer servidorCapacidades;
    protected static MockWebServer servidorReportes;

    @Autowired
    protected R2dbcEntityTemplate entityTemplate;

    protected WebTestClient webTestClient;

    @Autowired
    private ApplicationContext applicationContext;

    private int peticionesPrevias;

    // Sin cierre explícito: el contexto de Spring queda en caché apuntando a estos servidores
    @DynamicPropertySource
    static void configurarServiciosExternos(DynamicPropertyRegistry registry) throws IOException {
        if (servidorCapacidades == null) {
            servidorCapacidades = new MockWebServer();
            servidorCapacidades.start();
            servidorReportes = new MockWebServer();
            servidorReportes.start();
        }
        registry.add("services.capacidad.url",
                () -> "http://" + servidorCapacidades.getHostName() + ":" + servidorCapacidades.getPort());
        registry.add("services.capacidad.timeout-eliminacion", () -> TIMEOUT_ELIMINACION);
        registry.add("services.reporte.url",
                () -> "http://" + servidorReportes.getHostName() + ":" + servidorReportes.getPort());
        registry.add("services.reporte.espera-inicial", () -> ESPERA_INICIAL_REPORTE);
    }

    @BeforeEach
    void prepararEscenario() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext).build();
        peticionesPrevias = servidorCapacidades.getRequestCount();
        simularServicioDeReportes(() -> new MockResponse.Builder().code(204).build());
        StepVerifier.create(entityTemplate.delete(BootcampCapacidadEntity.class).all()
                        .then(entityTemplate.delete(BootcampEntity.class).all()))
                .expectNextCount(1)
                .verifyComplete();
    }

    protected Long crearBootcamp(String nombre, Long... capacidadIds) {
        List<Long> idGenerado = new ArrayList<>();
        StepVerifier.create(entityTemplate.insert(new BootcampEntity(null, nombre, DESCRIPCION, FECHA, SEMANAS))
                        .flatMap(bootcamp -> Flux.fromArray(capacidadIds)
                                .concatMap(capacidadId -> entityTemplate.insert(
                                        new BootcampCapacidadEntity(bootcamp.id(), capacidadId)))
                                .then(Mono.just(bootcamp.id()))))
                .consumeNextWith(idGenerado::add)
                .verifyComplete();
        return idGenerado.get(0);
    }

    /** El servidor es compartido: deja la cola solo con las peticiones de este test. */
    protected static void descartarPeticionesRegistradas() throws InterruptedException {
        while (servidorCapacidades.takeRequest(0, TimeUnit.SECONDS) != null) {
            // Cada takeRequest retira una petición anterior
        }
    }

    protected static void simularCapacidadesExistentes(Long... ids) {
        String cuerpo = Stream.of(ids)
                .map(id -> """
                        {"id": %d, "nombre": "%s", "tecnologias": [{"id": %d, "nombre": "%s"}]}
                        """.formatted(id, nombreCapacidad(id), idTecnologia(id), nombreTecnologia(id)))
                .collect(Collectors.joining(",", "[", "]"));
        servidorCapacidades.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo)
                .build());
    }

    protected static void simularServicioDeCapacidadesCaido() {
        servidorCapacidades.enqueue(new MockResponse.Builder().code(500).build());
    }

    protected static void simularServicioDeReportes(Callable<MockResponse> respuesta) {
        servidorReportes.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest peticion) {
                try {
                    return respuesta.call();
                } catch (Exception error) {
                    throw new IllegalStateException(error);
                }
            }
        });
    }

    protected static String nombreCapacidad(Long capacidadId) {
        return "Capacidad " + capacidadId;
    }

    /** Cada capacidad simulada tiene una única tecnología, derivada de su id. */
    protected static Long idTecnologia(Long capacidadId) {
        return capacidadId * 10;
    }

    protected static String nombreTecnologia(Long capacidadId) {
        return "Tecnología " + idTecnologia(capacidadId);
    }

    protected int contarPeticionesACapacidades() {
        return servidorCapacidades.getRequestCount() - peticionesPrevias;
    }

    protected static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado) {
        verificarError(respuesta, esperado, esperado.getMessage());
    }

    protected static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado,
                                         String mensaje) {
        respuesta.expectStatus().isEqualTo(esperado.getHttpStatus())
                .expectBody()
                .jsonPath("$.code").isEqualTo(esperado.getCode())
                .jsonPath("$.message").isEqualTo(mensaje)
                .jsonPath("$.timestamp").exists();
    }
}
