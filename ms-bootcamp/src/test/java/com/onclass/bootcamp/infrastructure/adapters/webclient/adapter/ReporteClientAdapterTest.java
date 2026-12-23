package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.infrastructure.adapters.webclient.config.ReporteClientProperties;
import com.onclass.bootcamp.infrastructure.adapters.webclient.mapper.ReporteClientMapper;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** El envío ocurre en segundo plano: cada test espera el log final para saber que terminó. */
@ExtendWith(OutputCaptureExtension.class)
class ReporteClientAdapterTest {

    private static final BootcampDetalle BOOTCAMP = new BootcampDetalle(10L, "Bootcamp Backend",
            "Formación en servicios reactivos", LocalDate.of(2027, 2, 1), 12, List.of(
            new Capacidad(1L, "Backend", List.of(new Tecnologia(7L, "Java"), new Tecnologia(8L, "SQL"))),
            new Capacidad(2L, "Nube", List.of(new Tecnologia(9L, "AWS")))));
    private static final String LOG_ENVIADO = "Reporte enviado del bootcamp con id 10";
    private static final String LOG_FALLIDO = "No se pudo enviar el reporte del bootcamp con id 10";
    private static final String LOG_REINTENTOS_AGOTADOS = "Retries exhausted: 3/3";
    private static final int REINTENTOS = 3;
    private static final Duration ESPERA_INICIAL = Duration.ofMillis(10);
    private static final Duration TIMEOUT_HOLGADO = Duration.ofSeconds(10);
    private static final Duration TIMEOUT_CORTO = Duration.ofMillis(500);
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
    void enviarReporte_enviaUnPutConLosDatosDelBootcamp(CapturedOutput output) throws Exception {
        // Given
        encolarRespuestas(204);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_ENVIADO);
        RecordedRequest peticion = servidor.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("PUT");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/reportes/bootcamps/10");
        JSONAssert.assertEquals("""
                {"nombre": "Bootcamp Backend", "descripcion": "Formación en servicios reactivos",
                 "fechaLanzamiento": "2027-02-01", "duracionSemanas": 12,
                 "capacidades": [
                   {"id": 1, "nombre": "Backend", "tecnologias": [{"id": 7, "nombre": "Java"}, {"id": 8, "nombre": "SQL"}]},
                   {"id": 2, "nombre": "Nube", "tecnologias": [{"id": 9, "nombre": "AWS"}]}]}
                """, peticion.getBody().utf8(), true);
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void enviarReporte_conUnaRespuesta500_reintentaHastaEnviarlo(CapturedOutput output) {
        // Given
        encolarRespuestas(500, 204);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_ENVIADO);
        assertThat(servidor.getRequestCount()).isEqualTo(2);
        assertThat(output).doesNotContain(LOG_FALLIDO);
    }

    @Test
    void enviarReporte_conRespuestas500_agotaLosReintentosYRegistraElErrorConElId(CapturedOutput output) {
        // Given
        encolarRespuestas(500, 500, 500, 500);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_FALLIDO);
        assertThat(servidor.getRequestCount()).isEqualTo(1 + REINTENTOS);
    }

    @Test
    void enviarReporte_conRespuesta400_registraElErrorSinReintentar(CapturedOutput output) {
        // Given
        encolarRespuestas(400);

        // When
        crearAdapter(TIMEOUT_HOLGADO).enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_FALLIDO);
        assertThat(servidor.getRequestCount()).isEqualTo(1);
    }

    @Test
    void enviarReporte_cuandoLaRespuestaSuperaElTimeout_reintentaHastaEnviarlo(CapturedOutput output) {
        // Given
        servidor.enqueue(new MockResponse.Builder().code(204)
                .headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());
        encolarRespuestas(204);

        // When
        crearAdapter(TIMEOUT_CORTO).enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_ENVIADO);
        assertThat(servidor.getRequestCount()).isEqualTo(2);
    }

    @Test
    void enviarReporte_conConexionRechazada_reintentaYRegistraElError(CapturedOutput output) {
        // Given
        ReporteClientAdapter adapter = crearAdapter(TIMEOUT_HOLGADO);
        servidor.close();

        // When
        adapter.enviarReporte(BOOTCAMP);

        // Then
        esperarLog(output, LOG_REINTENTOS_AGOTADOS);
        assertThat(output).contains(LOG_FALLIDO);
    }

    private ReporteClientAdapter crearAdapter(Duration timeout) {
        String url = "http://" + servidor.getHostName() + ":" + servidor.getPort();
        return new ReporteClientAdapter(WebClient.create(url),
                new ReporteClientProperties(url, timeout, REINTENTOS, ESPERA_INICIAL), new ReporteClientMapper());
    }

    private void encolarRespuestas(int... estados) {
        for (int estado : estados) {
            servidor.enqueue(new MockResponse.Builder().code(estado).build());
        }
    }

    private static void esperarLog(CapturedOutput output, String mensaje) {
        await().untilAsserted(() -> assertThat(output).contains(mensaje));
    }
}
