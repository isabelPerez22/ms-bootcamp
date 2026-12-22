package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.infrastructure.adapters.webclient.config.CapacidadClientProperties;
import com.onclass.bootcamp.infrastructure.adapters.webclient.mapper.CapacidadClientMapper;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class CapacidadClientAdapterTest {

    private static final List<Long> IDS = List.of(1L, 2L, 3L);
    private static final Duration TIMEOUT_HOLGADO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_CORTO = Duration.ofMillis(200);
    private static final long DEMORA_RESPUESTA_SEGUNDOS = 2;

    private MockWebServer servidor;

    @BeforeEach
    void setUp() throws IOException {
        servidor = new MockWebServer();
        servidor.start();
    }

    @AfterEach
    void tearDown() {
        servidor.close();
    }

    @Test
    void findExistingIds_conRespuesta200_retornaLosIdsRecibidos() {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Backend", "tecnologias": [{"id": 7, "nombre": "Java"}]},
                 {"id": 3, "nombre": "Datos", "tecnologias": []}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS))
                .expectNext(Set.of(1L, 3L))
                .verifyComplete();
    }

    @Test
    void findExistingIds_consultaTodosLosIdsEnUnaSolaPeticionGet() throws InterruptedException {
        // Given
        servidor.enqueue(respuestaJson("[]").build());

        // When
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findExistingIds(IDS))
                .expectNext(Set.of())
                .verifyComplete();

        // Then
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("GET");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/capacidades/detalle");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 404, 500, 503})
    void findExistingIds_conRespuestaDeError_fallaConErrorDelServicio(int status) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(status).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findExistingIds_conCuerpoIlegible_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("no es json").build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO));
    }

    @Test
    void findExistingIds_cuandoLaRespuestaSuperaElTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("[]").headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_CORTO));
    }

    @Test
    void findExistingIds_conConexionRechazada_fallaConErrorDelServicio() {
        // Given
        CapacidadClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When / Then
        verificarErrorDelServicio(adapter);
    }

    @Test
    void findAllByIds_conRespuesta200_retornaCadaCapacidadConSusTecnologiasEnUnaSolaPeticion() {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Backend", "tecnologias": [{"id": 7, "nombre": "Java"}, {"id": 8, "nombre": "SQL"}]},
                 {"id": 2, "nombre": "Datos", "tecnologias": []},
                 {"id": 3, "nombre": "Nube"}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS))
                .expectNext(List.of(
                        new Capacidad(1L, "Backend", List.of(new Tecnologia(7L, "Java"), new Tecnologia(8L, "SQL"))),
                        new Capacidad(2L, "Datos", List.of()),
                        new Capacidad(3L, "Nube", List.of())))
                .verifyComplete();
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void findAllByIds_cuandoFaltanCapacidades_retornaLasEncontradasYLoAvisaEnElLog(CapturedOutput output) {
        // Given
        servidor.enqueue(respuestaJson("""
                [{"id": 1, "nombre": "Backend", "tecnologias": []}]
                """).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS))
                .expectNext(List.of(new Capacidad(1L, "Backend", List.of())))
                .verifyComplete();
        assertThat(output).contains("ms-capacidad no devolvió 2 de las capacidades asociadas");
    }

    @Test
    void findAllByIds_conRespuesta500_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(500).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).findAllByIds(IDS));
    }

    @Test
    void findAllByIds_cuandoLaRespuestaSuperaElTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(respuestaJson("[]").headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_CORTO).findAllByIds(IDS));
    }

    @Test
    void deleteAllByIds_conRespuesta204_completaConUnaSolaPeticionDelete() throws InterruptedException {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(204).build());

        // When / Then
        StepVerifier.create(crearAdapter(TIMEOUT_HOLGADO).deleteAllByIds(IDS)).verifyComplete();
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("DELETE");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/capacidades");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 500, 503})
    void deleteAllByIds_conRespuestaDeError_fallaConErrorDelServicio(int status) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(status).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO).deleteAllByIds(IDS));
    }

    @Test
    void deleteAllByIds_cuandoSuperaSuPropioTimeout_fallaConErrorDelServicio() {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(204)
                .headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarErrorDelServicio(crearAdapter(TIMEOUT_HOLGADO, TIMEOUT_CORTO).deleteAllByIds(IDS));
    }

    private CapacidadClientAdapter crearAdapter(Duration timeout) {
        return crearAdapter(timeout, TIMEOUT_HOLGADO);
    }

    private CapacidadClientAdapter crearAdapter(Duration timeout, Duration timeoutEliminacion) {
        String url = "http://" + servidor.getHostName() + ":" + servidor.getPort();
        return new CapacidadClientAdapter(
                WebClient.create(url), new CapacidadClientProperties(url, timeout, timeoutEliminacion), new CapacidadClientMapper());
    }

    private static void verificarErrorDelServicio(CapacidadClientAdapter adapter) {
        verificarErrorDelServicio(adapter.findExistingIds(IDS));
    }

    private static void verificarErrorDelServicio(Mono<?> resultado) {
        StepVerifier.create(resultado)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
                })
                .verify();
    }

    private static MockResponse.Builder respuestaJson(String cuerpo) {
        return new MockResponse.Builder()
                .code(200)
                .addHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(cuerpo);
    }
}
