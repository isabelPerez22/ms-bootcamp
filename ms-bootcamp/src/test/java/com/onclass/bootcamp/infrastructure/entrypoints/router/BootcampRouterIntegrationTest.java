package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.TestcontainersConfiguration;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMPS_PATH;
import static org.assertj.core.api.Assertions.assertThat;

/** Contexto completo con MySQL en Testcontainers y ms-capacidad simulado, con las tablas limpias en cada test. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BootcampRouterIntegrationTest {

    private static final String NOMBRE = "Bootcamp Backend";
    private static final String DESCRIPCION = "Formación en servicios reactivos";
    private static final LocalDate FECHA = LocalDate.of(2027, 2, 1);
    private static final int SEMANAS = 12;

    private static MockWebServer servidorCapacidades;

    @Autowired
    private R2dbcEntityTemplate entityTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    private WebTestClient webTestClient;
    private int peticionesPrevias;

    // Sin cierre explícito: el contexto de Spring queda en caché apuntando a este servidor
    @DynamicPropertySource
    static void configurarServicioDeCapacidades(DynamicPropertyRegistry registry) throws IOException {
        servidorCapacidades = new MockWebServer();
        servidorCapacidades.start();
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

    @Test
    void registrarBootcamp_conDatosValidos_responde201ConElRecurso() {
        // Given
        simularCapacidadesExistentes(1L, 2L);

        // When / Then
        registrar(List.of(1L, 2L))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isNumber()
                .jsonPath("$.nombre").isEqualTo(NOMBRE)
                .jsonPath("$.descripcion").isEqualTo(DESCRIPCION)
                .jsonPath("$.fechaLanzamiento").isEqualTo("2027-02-01")
                .jsonPath("$.duracionSemanas").isEqualTo(SEMANAS)
                .jsonPath("$.capacidadIds").isEqualTo(List.of(1, 2));
    }

    @Test
    void registrarBootcamp_conDatosValidos_persisteElBootcampYSusAsociaciones() {
        // Given
        simularCapacidadesExistentes(1L, 2L);

        // When
        registrar(List.of(1L, 2L)).expectStatus().isCreated();

        // Then
        StepVerifier.create(entityTemplate.select(BootcampEntity.class).one().zipWith(
                        entityTemplate.select(BootcampCapacidadEntity.class).all().collectList()))
                .assertNext(guardado -> {
                    Long id = guardado.getT1().id();
                    assertThat(guardado.getT1())
                            .isEqualTo(new BootcampEntity(id, NOMBRE, DESCRIPCION, FECHA, SEMANAS));
                    assertThat(guardado.getT2()).containsExactlyInAnyOrder(
                            new BootcampCapacidadEntity(id, 1L), new BootcampCapacidadEntity(id, 2L));
                })
                .verifyComplete();
    }

    @Test
    void registrarBootcamp_conCapacidadesRepetidas_responde400SinConsultarElServicioNiGuardar() {
        verificarError(registrar(List.of(1L, 1L)), TechnicalMessage.CAPACIDADES_DUPLICADAS);
        verificarQueNoSeConsultoNiGuardo();
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"2027-02-30\"", "\"01/02/2027\"", "\"mañana\"", "\"\"", "null", "true"})
    void registrarBootcamp_conFechaInvalida_responde400IndicandoLaFecha(String fecha) {
        verificarError(registrarCuerpo(crearCuerpo(fecha, "12")), TechnicalMessage.INVALID_FECHA);
        verificarQueNoSeConsultoNiGuardo();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.5", "\"doce\""})
    void registrarBootcamp_conDuracionNoEntera_responde400ConSolicitudInvalida(String duracion) {
        verificarError(registrarCuerpo(crearCuerpo("\"2027-02-01\"", duracion)), TechnicalMessage.INVALID_REQUEST);
        verificarQueNoSeConsultoNiGuardo();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{ \"nombre\": "})
    void registrarBootcamp_conCuerpoVacioOMalformado_responde400ConSolicitudInvalida(String cuerpo) {
        verificarError(registrarCuerpo(cuerpo), TechnicalMessage.INVALID_REQUEST);
    }

    @Test
    void registrarBootcamp_conCapacidadesInexistentes_responde404IndicandoCualesYNoGuarda() {
        // Given
        simularCapacidadesExistentes(1L);

        // When / Then
        verificarError(registrar(List.of(1L, 98L, 99L)), TechnicalMessage.CAPACIDAD_NOT_FOUND,
                TechnicalMessage.CAPACIDAD_NOT_FOUND.getMessage() + ": 98, 99");
        verificarQueNoHayDatosGuardados();
    }

    @Test
    void registrarBootcamp_conServicioDeCapacidadesCaido_responde503YNoGuarda() {
        // Given
        servidorCapacidades.enqueue(new MockResponse.Builder().code(500).build());

        // When / Then
        verificarError(registrar(List.of(1L, 2L)), TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        verificarQueNoHayDatosGuardados();
    }

    @Test
    void apiDocs_documentaElRegistroConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + BOOTCAMPS_PATH + "'].post.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("201", "400", "404", "500", "503"));
    }

    /** Una restricción temporal en MySQL rechaza la última asociación, después de insertar todo lo anterior. */
    @Nested
    class CuandoFallaElGuardadoDeUnaAsociacion {

        private static final long ID_RECHAZADO = 999L;

        @BeforeEach
        void agregarRestriccion() {
            ejecutarSql("ALTER TABLE bootcamp_capacidad ADD CONSTRAINT ck_rechazo_test CHECK (capacidad_id <> "
                    + ID_RECHAZADO + ")");
        }

        @AfterEach
        void quitarRestriccion() {
            ejecutarSql("ALTER TABLE bootcamp_capacidad DROP CHECK ck_rechazo_test");
        }

        @Test
        void registrarBootcamp_revierteElBootcampYLasAsociacionesYaInsertadas() {
            // Given
            simularCapacidadesExistentes(1L, 2L, ID_RECHAZADO);

            // When / Then
            verificarError(registrar(List.of(1L, 2L, ID_RECHAZADO)), TechnicalMessage.INTERNAL_ERROR);
            verificarQueNoHayDatosGuardados();
        }

        private void ejecutarSql(String sql) {
            StepVerifier.create(entityTemplate.getDatabaseClient().sql(sql).then()).verifyComplete();
        }
    }

    private WebTestClient.ResponseSpec registrar(List<Long> capacidadIds) {
        return webTestClient.post().uri(BOOTCAMPS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new BootcampRequest(NOMBRE, DESCRIPCION, FECHA, SEMANAS, capacidadIds))
                .exchange();
    }

    private WebTestClient.ResponseSpec registrarCuerpo(String cuerpo) {
        return webTestClient.post().uri(BOOTCAMPS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo)
                .exchange();
    }

    private static String crearCuerpo(String fecha, String duracion) {
        return """
                {"nombre": "%s", "descripcion": "%s", "fechaLanzamiento": %s, "duracionSemanas": %s,
                 "capacidadIds": [1, 2]}
                """.formatted(NOMBRE, DESCRIPCION, fecha, duracion);
    }

    private static void simularCapacidadesExistentes(Long... ids) {
        String cuerpo = Stream.of(ids)
                .map(id -> "{\"id\": %d, \"nombre\": \"Capacidad %d\", \"tecnologias\": []}".formatted(id, id))
                .collect(Collectors.joining(",", "[", "]"));
        servidorCapacidades.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo)
                .build());
    }

    private static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado) {
        verificarError(respuesta, esperado, esperado.getMessage());
    }

    private static void verificarError(WebTestClient.ResponseSpec respuesta, TechnicalMessage esperado,
                                       String mensaje) {
        respuesta.expectStatus().isEqualTo(esperado.getHttpStatus())
                .expectBody()
                .jsonPath("$.code").isEqualTo(esperado.getCode())
                .jsonPath("$.message").isEqualTo(mensaje)
                .jsonPath("$.timestamp").exists();
    }

    private void verificarQueNoSeConsultoNiGuardo() {
        assertThat(servidorCapacidades.getRequestCount()).isEqualTo(peticionesPrevias);
        verificarQueNoHayDatosGuardados();
    }

    private void verificarQueNoHayDatosGuardados() {
        StepVerifier.create(entityTemplate.select(BootcampEntity.class).all()).verifyComplete();
        StepVerifier.create(entityTemplate.select(BootcampCapacidadEntity.class).all()).verifyComplete();
    }
}
