package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import mockwebserver3.MockResponse;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.test.StepVerifier;

import java.util.concurrent.TimeUnit;

import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMPS_PATH;
import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMP_POR_ID_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class EliminarBootcampIntegrationTest extends BootcampIntegrationTestBase {

    /** Mayor que el timeout de eliminación configurado para las pruebas. */
    private static final long DEMORA_RESPUESTA_SEGUNDOS = 3;

    @Test
    void eliminarBootcamp_conCapacidadExclusivaYCompartida_enviaABorrarSoloLaExclusiva() throws InterruptedException {
        // Given
        descartarPeticionesRegistradas();
        Long eliminado = crearBootcamp("Backend", 1L, 2L, 4L);
        Long conservado = crearBootcamp("Datos", 2L, 3L);
        simularEliminacionDeCapacidades();

        // When
        eliminar(eliminado).expectStatus().isNoContent().expectBody().isEmpty();

        // Then
        assertThat(contarPeticionesACapacidades()).isEqualTo(1);
        RecordedRequest peticion = servidorCapacidades.takeRequest();
        assertThat(peticion.getMethod()).isEqualTo("DELETE");
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/capacidades");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,4");
        verificarBootcampsGuardados(conservado);
        verificarAsociacionesGuardadas(
                new BootcampCapacidadEntity(conservado, 2L), new BootcampCapacidadEntity(conservado, 3L));
    }

    @Test
    void eliminarBootcamp_conTodasLasCapacidadesCompartidas_lasConservaSinLlamarAlServicio() {
        // Given
        Long eliminado = crearBootcamp("Backend", 1L, 2L);
        Long conservado = crearBootcamp("Datos", 1L, 2L);

        // When
        eliminar(eliminado).expectStatus().isNoContent();

        // Then
        assertThat(contarPeticionesACapacidades()).isZero();
        verificarBootcampsGuardados(conservado);
        verificarAsociacionesGuardadas(
                new BootcampCapacidadEntity(conservado, 1L), new BootcampCapacidadEntity(conservado, 2L));
    }

    @Test
    void eliminarBootcamp_yaEliminado_responde404() {
        // Given
        Long id = crearBootcamp("Backend", 1L);
        simularEliminacionDeCapacidades();
        eliminar(id).expectStatus().isNoContent();

        // When / Then
        verificarError(eliminar(id), TechnicalMessage.BOOTCAMP_NOT_FOUND);
        assertThat(contarPeticionesACapacidades()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "9223372036854775808"})
    void eliminarBootcamp_conIdNoNumerico_responde400(String id) {
        verificarError(eliminar(id), TechnicalMessage.INVALID_ID);
        assertThat(contarPeticionesACapacidades()).isZero();
    }

    @Test
    void eliminarBootcamp_cuandoElServicioResponde500_responde503YDejaElBootcampIntacto() {
        // Given
        Long id = crearBootcamp("Backend", 1L, 2L);
        simularServicioDeCapacidadesCaido();

        // When / Then
        verificarError(eliminar(id), TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        verificarBootcampIntacto(id);
    }

    @Test
    void eliminarBootcamp_cuandoElServicioSuperaElTimeout_responde503YDejaElBootcampIntacto() {
        // Given
        Long id = crearBootcamp("Backend", 1L, 2L);
        servidorCapacidades.enqueue(new MockResponse.Builder().code(204)
                .headersDelay(DEMORA_RESPUESTA_SEGUNDOS, TimeUnit.SECONDS).build());

        // When / Then
        verificarError(eliminar(id), TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        verificarBootcampIntacto(id);
    }

    @Test
    void apiDocs_documentaLaEliminacionConTodasSusRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + BOOTCAMP_POR_ID_PATH + "'].delete.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("204", "400", "404", "500", "503"));
    }

    private WebTestClient.ResponseSpec eliminar(Object id) {
        return webTestClient.delete().uri(BOOTCAMPS_PATH + "/" + id).exchange();
    }

    private static void simularEliminacionDeCapacidades() {
        servidorCapacidades.enqueue(new MockResponse.Builder().code(204).build());
    }

    private void verificarBootcampIntacto(Long id) {
        assertThat(contarPeticionesACapacidades()).isEqualTo(1);
        StepVerifier.create(entityTemplate.select(BootcampEntity.class).all())
                .expectNext(new BootcampEntity(id, "Backend", DESCRIPCION, FECHA, SEMANAS))
                .verifyComplete();
        verificarAsociacionesGuardadas(new BootcampCapacidadEntity(id, 1L), new BootcampCapacidadEntity(id, 2L));
    }

    private void verificarBootcampsGuardados(Long... ids) {
        StepVerifier.create(entityTemplate.select(BootcampEntity.class).all().map(BootcampEntity::id).collectList())
                .assertNext(guardados -> assertThat(guardados).containsExactlyInAnyOrder(ids))
                .verifyComplete();
    }

    private void verificarAsociacionesGuardadas(BootcampCapacidadEntity... esperadas) {
        StepVerifier.create(entityTemplate.select(BootcampCapacidadEntity.class).all().collectList())
                .assertNext(guardadas -> assertThat(guardadas).containsExactlyInAnyOrder(esperadas))
                .verifyComplete();
    }
}
