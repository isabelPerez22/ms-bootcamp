package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampDetalleResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampPaginaResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.TecnologiaResponse;
import mockwebserver3.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static com.onclass.bootcamp.infrastructure.entrypoints.router.BootcampRouter.BOOTCAMPS_PATH;
import static org.assertj.core.api.Assertions.assertThat;

class ListarBootcampsIntegrationTest extends BootcampIntegrationTestBase {

    private static final String DESCRIPCION = "Descripción";
    private static final LocalDate FECHA = LocalDate.of(2027, 2, 1);
    private static final int SEMANAS = 12;
    private static final Long[] TODAS_LAS_CAPACIDADES = {1L, 2L, 3L, 4L};

    // El orden de creación no coincide con ninguno de los cuatro órdenes posibles
    @ParameterizedTest
    @CsvSource({
            "nombre, asc, Backend Datos Frontend",
            "nombre, desc, Frontend Datos Backend",
            "cantidadCapacidades, asc, Frontend Backend Datos",
            "cantidadCapacidades, desc, Datos Backend Frontend"
    })
    void listarBootcamps_conCadaCombinacionDeOrden_respetaElOrdenPedido(
            String sortBy, String direction, String nombresEsperados) {
        // Given
        crearBootcamp("Backend", 1L, 2L);
        crearBootcamp("Frontend", 1L);
        crearBootcamp("Datos", 1L, 2L, 3L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        BootcampPaginaResponse pagina = listarConExito("?sortBy=" + sortBy + "&direction=" + direction);

        // Then
        assertThat(nombres(pagina)).containsExactly(nombresEsperados.split(" "));
    }

    @Test
    void listarBootcamps_sinParametros_usaLosValoresPorDefecto() {
        // Given
        Stream.of("K", "J", "I", "H", "G", "F", "E", "D", "C", "B", "A")
                .forEach(nombre -> crearBootcamp(nombre, 1L));
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        BootcampPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(nombres(pagina)).containsExactly("A", "B", "C", "D", "E", "F", "G", "H", "I", "J");
        assertThat(pagina.page()).isZero();
        assertThat(pagina.size()).isEqualTo(10);
    }

    @Test
    void listarBootcamps_segundaPagina_retornaElRestoConLosTotales() {
        // Given
        crearBootcamp("A", 1L);
        crearBootcamp("B", 1L);
        crearBootcamp("C", 1L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        BootcampPaginaResponse pagina = listarConExito("?page=1&size=2");

        // Then
        assertThat(nombres(pagina)).containsExactly("C");
        assertThat(pagina.page()).isEqualTo(1);
        assertThat(pagina.size()).isEqualTo(2);
        assertThat(pagina.totalElements()).isEqualTo(3);
        assertThat(pagina.totalPages()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"asc", "desc"})
    void listarBootcamps_conEmpateEnCantidad_desempataPorIdEntrePaginas(String direction) {
        // Given
        crearBootcamp("Z", 1L);
        crearBootcamp("M", 2L);
        crearBootcamp("A", 3L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);
        String orden = "&size=2&sortBy=cantidadCapacidades&direction=" + direction;

        // When
        List<String> primera = nombres(listarConExito("?page=0" + orden));
        List<String> segunda = nombres(listarConExito("?page=1" + orden));

        // Then
        assertThat(primera).containsExactly("Z", "M");
        assertThat(segunda).containsExactly("A");
    }

    @ParameterizedTest
    @ValueSource(strings = {"asc", "desc"})
    void listarBootcamps_conNombresIguales_desempataPorId(String direction) {
        // Given
        Long primero = crearBootcamp("Backend", 1L, 2L);
        Long segundo = crearBootcamp("Backend", 1L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        BootcampPaginaResponse pagina = listarConExito("?sortBy=nombre&direction=" + direction);

        // Then
        assertThat(pagina.content()).extracting(BootcampDetalleResponse::id).containsExactly(primero, segundo);
    }

    @Test
    void listarBootcamps_retornaCadaBootcampConSusCapacidadesYTecnologias() {
        // Given
        Long id = crearBootcamp("Backend", 2L, 1L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        BootcampPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(pagina.content()).containsExactly(
                new BootcampDetalleResponse(id, "Backend", DESCRIPCION, FECHA, SEMANAS, List.of(
                        crearCapacidadEsperada(1L), crearCapacidadEsperada(2L))));
    }

    @Test
    void listarBootcamps_conCapacidadesCompartidas_consultaElServicioUnaVezConIdsSinRepetir()
            throws InterruptedException {
        // Given
        descartarPeticionesRegistradas();
        crearBootcamp("A", 1L, 2L);
        crearBootcamp("B", 2L, 3L);
        simularCapacidadesExistentes(TODAS_LAS_CAPACIDADES);

        // When
        listarConExito("");

        // Then
        assertThat(contarPeticionesACapacidades()).isEqualTo(1);
        RecordedRequest peticion = servidorCapacidades.takeRequest();
        assertThat(peticion.getUrl().encodedPath()).isEqualTo("/api/capacidades/detalle");
        assertThat(peticion.getUrl().queryParameter("ids")).isEqualTo("1,2,3");
    }

    @Test
    void listarBootcamps_sinBootcamps_responde200ConPaginaVaciaSinConsultarCapacidades() {
        // When
        BootcampPaginaResponse pagina = listarConExito("");

        // Then
        assertThat(pagina).isEqualTo(new BootcampPaginaResponse(List.of(), 0, 10, 0, 0));
        assertThat(contarPeticionesACapacidades()).isZero();
    }

    @Test
    void listarBootcamps_masAllaDeLaUltimaPagina_responde200SinContenidoYConLosTotales() {
        // Given
        crearBootcamp("A", 1L);

        // When
        BootcampPaginaResponse pagina = listarConExito("?page=" + Integer.MAX_VALUE + "&size=50");

        // Then
        assertThat(pagina.content()).isEmpty();
        assertThat(pagina.totalElements()).isEqualTo(1);
        assertThat(contarPeticionesACapacidades()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "page=abc", "page=", "size=0", "size=51", "size=1.5"})
    void listarBootcamps_conPaginacionInvalida_responde400(String parametro) {
        verificarError(listar("?" + parametro), TechnicalMessage.INVALID_PAGINACION);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sortBy=descripcion", "sortBy=", "direction=arriba", "direction=ASC",
            "sortBy=nombre;DROP TABLE bootcamps"})
    void listarBootcamps_conOrdenInvalido_responde400(String parametro) {
        verificarError(listar("?" + parametro), TechnicalMessage.INVALID_ORDEN);
    }

    @Test
    void listarBootcamps_conServicioDeCapacidadesCaido_responde503() {
        // Given
        crearBootcamp("A", 1L);
        simularServicioDeCapacidadesCaido();

        // When / Then
        verificarError(listar(""), TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
    }

    @Test
    void apiDocs_documentaElListadoConSusParametrosYRespuestas() {
        webTestClient.get().uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.paths['" + BOOTCAMPS_PATH + "'].get.responses.keys()")
                .value(respuestas -> assertThat(respuestas.toString()).contains("200", "400", "500", "503"))
                .jsonPath("$.paths['" + BOOTCAMPS_PATH + "'].get.parameters[*].name")
                .isEqualTo(List.of("page", "size", "sortBy", "direction"));
    }

    private Long crearBootcamp(String nombre, Long... capacidadIds) {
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

    private static CapacidadResponse crearCapacidadEsperada(Long id) {
        return new CapacidadResponse(id, nombreCapacidad(id),
                List.of(new TecnologiaResponse(idTecnologia(id), nombreTecnologia(id))));
    }

    /** El servidor es compartido: deja la cola solo con las peticiones de este test. */
    private static void descartarPeticionesRegistradas() throws InterruptedException {
        while (servidorCapacidades.takeRequest(0, TimeUnit.SECONDS) != null) {
            // Cada takeRequest retira una petición anterior
        }
    }

    private WebTestClient.ResponseSpec listar(String parametros) {
        return webTestClient.get().uri(BOOTCAMPS_PATH + parametros).exchange();
    }

    private BootcampPaginaResponse listarConExito(String parametros) {
        return listar(parametros)
                .expectStatus().isOk()
                .expectBody(BootcampPaginaResponse.class)
                .returnResult()
                .getResponseBody();
    }

    private static List<String> nombres(BootcampPaginaResponse pagina) {
        return pagina.content().stream().map(BootcampDetalleResponse::nombre).toList();
    }
}
