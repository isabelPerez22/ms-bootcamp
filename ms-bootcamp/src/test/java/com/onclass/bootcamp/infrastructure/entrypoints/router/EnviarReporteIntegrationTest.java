package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import mockwebserver3.MockResponse;
import mockwebserver3.RecordedRequest;
import mockwebserver3.SocketEffect;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMPS_PATH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@ExtendWith(OutputCaptureExtension.class)
class EnviarReporteIntegrationTest extends BootcampIntegrationTestBase {

    private static final String NOMBRE = "Bootcamp Backend";
    private static final long ESPERA_MAXIMA_SEGUNDOS = 5;

    @Test
    void registrarBootcamp_enviaElReporteConUnaSolaConsultaACapacidades() throws Exception {
        // When
        Long id = registrarBootcamp();

        // Then
        JSONAssert.assertEquals("""
                {"nombre": "%s", "descripcion": "%s", "fechaLanzamiento": "%s", "duracionSemanas": %d,
                 "capacidades": [{"id": 1, "nombre": "%s", "tecnologias": [{"id": %d, "nombre": "%s"}]}]}
                """.formatted(NOMBRE, DESCRIPCION, FECHA, SEMANAS,
                nombreCapacidad(1L), idTecnologia(1L), nombreTecnologia(1L)), esperarReporte(id).getBody().utf8(), true);
        assertThat(contarPeticionesACapacidades()).isEqualTo(1);
    }

    @Test
    void registrarBootcamp_conServicioDeReportesLento_responde201SinEsperarlo() throws InterruptedException {
        // Given: ms-reporte no responde hasta que el test lo libere
        CountDownLatch liberarReportes = new CountDownLatch(1);
        simularServicioDeReportes(() -> {
            liberarReportes.await();
            return new MockResponse.Builder().code(204).build();
        });

        try {
            // When: el 201 llega con ms-reporte todavía retenido
            Long id = registrarBootcamp();

            // Then
            verificarQueQuedoGuardado(id);
            liberarReportes.countDown();
            assertThat(esperarReporte(id)).isNotNull();
        } finally {
            liberarReportes.countDown();
        }
    }

    @Test
    void registrarBootcamp_conServicioDeReportesCaido_responde201YConservaElBootcamp(CapturedOutput output) {
        // Given
        simularServicioDeReportes(() -> new MockResponse.Builder()
                .onResponseStart(new SocketEffect.CloseSocket()).build());

        // When
        Long id = registrarBootcamp();

        // Then
        await().untilAsserted(() ->
                assertThat(output).contains("No se pudo enviar el reporte del bootcamp con id " + id));
        verificarQueQuedoGuardado(id);
    }

    private Long registrarBootcamp() {
        simularCapacidadesExistentes(1L);
        return webTestClient.post().uri(BOOTCAMPS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new BootcampRequest(NOMBRE, DESCRIPCION, FECHA, SEMANAS, List.of(1L)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BootcampResponse.class)
                .returnResult()
                .getResponseBody()
                .id();
    }

    private void verificarQueQuedoGuardado(Long id) {
        StepVerifier.create(entityTemplate.select(BootcampEntity.class).all())
                .expectNext(new BootcampEntity(id, NOMBRE, DESCRIPCION, FECHA, SEMANAS))
                .verifyComplete();
    }

    /** El servidor es compartido: omite los reportes de bootcamps registrados por otros tests. */
    private static RecordedRequest esperarReporte(Long id) throws InterruptedException {
        RecordedRequest peticion;
        do {
            peticion = servidorReportes.takeRequest(ESPERA_MAXIMA_SEGUNDOS, TimeUnit.SECONDS);
        } while (peticion != null && !peticion.getUrl().encodedPath().equals("/api/reportes/bootcamps/" + id));
        return peticion;
    }
}
