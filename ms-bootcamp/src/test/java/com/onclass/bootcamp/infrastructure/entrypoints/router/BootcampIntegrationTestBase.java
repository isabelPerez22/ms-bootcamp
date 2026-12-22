package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.TestcontainersConfiguration;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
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
import reactor.test.StepVerifier;

import java.io.IOException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Contexto completo con MySQL en Testcontainers y ms-capacidad simulado, con las tablas limpias en cada test. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
abstract class BootcampIntegrationTestBase {

    protected static MockWebServer servidorCapacidades;

    @Autowired
    protected R2dbcEntityTemplate entityTemplate;

    protected WebTestClient webTestClient;

    @Autowired
    private ApplicationContext applicationContext;

    private int peticionesPrevias;

    // Sin cierre explícito: el contexto de Spring queda en caché apuntando a este servidor
    @DynamicPropertySource
    static void configurarServicioDeCapacidades(DynamicPropertyRegistry registry) throws IOException {
        if (servidorCapacidades == null) {
            servidorCapacidades = new MockWebServer();
            servidorCapacidades.start();
        }
        registry.add("services.capacidad.url",
                () -> "http://" + servidorCapacidades.getHostName() + ":" + servidorCapacidades.getPort());
    }

    @BeforeEach
    void prepararEscenario() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext).build();
        peticionesPrevias = servidorCapacidades.getRequestCount();
        StepVerifier.create(entityTemplate.delete(BootcampCapacidadEntity.class).all()
                        .then(entityTemplate.delete(BootcampEntity.class).all()))
                .expectNextCount(1)
                .verifyComplete();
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
