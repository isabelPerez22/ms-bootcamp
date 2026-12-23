package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResumenResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMPS_DETALLE_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class ConsultarBootcampsPorIdsIntegrationTest extends BootcampIntegrationTestBase {

    private static final long ID_INEXISTENTE = Long.MAX_VALUE;

    @Test
    void consultarBootcampsPorIds_conIdsExistentes_responde200SoloConLosSolicitadosSinLlamarACapacidades() {
        // Given
        Long idBackend = crearBootcamp("Backend", 1L, 2L);
        Long idDatos = crearBootcamp("Datos", 2L);
        crearBootcamp("No solicitado", 1L);

        // When / Then
        assertThat(consultarConExito(idBackend + "," + idDatos)).containsExactlyInAnyOrder(
                new BootcampResumenResponse(idBackend, "Backend", FECHA, SEMANAS),
                new BootcampResumenResponse(idDatos, "Datos", FECHA, SEMANAS));
        assertThat(contarPeticionesACapacidades()).isZero();
    }

    @Test
    void consultarBootcampsPorIds_respondeSoloLosCamposDelContrato() {
        // Given
        Long id = crearBootcamp("Backend", 1L);

        // When / Then
        consultar("?ids=" + id)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].length()").isEqualTo(4)
                .jsonPath("$[0].id").isEqualTo(id)
                .jsonPath("$[0].nombre").isEqualTo("Backend")
                .jsonPath("$[0].fechaLanzamiento").isEqualTo(FECHA.toString())
                .jsonPath("$[0].duracionSemanas").isEqualTo(SEMANAS);
    }

    @Test
    void consultarBootcampsPorIds_conAlgunIdInexistente_loOmiteDeLaRespuesta() {
        // Given
        Long id = crearBootcamp("Backend", 1L);

        // When / Then
        assertThat(consultarConExito(id + "," + ID_INEXISTENTE))
                .extracting(BootcampResumenResponse::id)
                .containsExactly(id);
    }

    @Test
    void consultarBootcampsPorIds_conIdRepetido_retornaElBootcampUnaSolaVez() {
        // Given
        Long id = crearBootcamp("Backend", 1L);

        // When / Then
        assertThat(consultarConExito(id + "," + id)).hasSize(1);
    }

    @Test
    void consultarBootcampsPorIds_sinCoincidencias_responde200ConListaVacia() {
        assertThat(consultarConExito(String.valueOf(ID_INEXISTENTE))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?ids=", "?ids=abc", "?ids=1,abc", "?ids=1,", "?ids=1.5"})
    void consultarBootcampsPorIds_conIdsAusentesVaciosONoNumericos_responde400(String parametros) {
        verificarError(consultar(parametros), TechnicalMessage.INVALID_IDS);
    }

    @Test
    void apiDocs_documentaLaConsultaPorIdsConSuParametroYRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + BOOTCAMPS_DETALLE_PATH + "'].get.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("200", "400", "500"))
                .jsonPath("$.paths['" + BOOTCAMPS_DETALLE_PATH + "'].get.parameters[*].name")
                .isEqualTo("ids");
    }

    private WebTestClient.ResponseSpec consultar(String parametros) {
        return webTestClient.get().uri(BOOTCAMPS_DETALLE_PATH + parametros).exchange();
    }

    private List<BootcampResumenResponse> consultarConExito(String ids) {
        return consultar("?ids=" + ids)
                .expectStatus().isOk()
                .expectBodyList(BootcampResumenResponse.class)
                .returnResult()
                .getResponseBody();
    }
}
