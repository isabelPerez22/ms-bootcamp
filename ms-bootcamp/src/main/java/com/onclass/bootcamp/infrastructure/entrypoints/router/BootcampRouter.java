package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampPaginaResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResumenResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ErrorResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.bootcamp.infrastructure.entrypoints.handler.BootcampHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * Rutas funcionales del microservicio. Cada ruta necesita su @RouterOperation para aparecer en Swagger.
 */
@Configuration
public class BootcampRouter {

    public static final String BOOTCAMPS_PATH = "/api/bootcamps";
    public static final String BOOTCAMP_POR_ID_PATH = BOOTCAMPS_PATH + "/{" + BootcampHandler.VARIABLE_ID + "}";
    public static final String BOOTCAMPS_DETALLE_PATH = BOOTCAMPS_PATH + "/detalle";
    private static final String TAG_BOOTCAMPS = "Bootcamps";

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = BOOTCAMPS_PATH,
                    method = RequestMethod.POST,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = BootcampHandler.class,
                    beanMethod = "registrarBootcamp",
                    operation = @Operation(
                            operationId = "registrarBootcamp",
                            summary = "Registrar un bootcamp",
                            description = "Registra un bootcamp con entre " + Bootcamp.MINIMO_CAPACIDADES + " y "
                                    + Bootcamp.MAXIMO_CAPACIDADES + " capacidades existentes y sin repetir.",
                            tags = {TAG_BOOTCAMPS},
                            requestBody = @RequestBody(
                                    required = true,
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = BootcampRequest.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Bootcamp registrado",
                                            content = @Content(schema = @Schema(implementation = BootcampResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Solicitud inválida",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "404",
                                            description = "Alguna capacidad no existe; el mensaje indica cuáles",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-capacidad no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = BOOTCAMPS_PATH,
                    method = RequestMethod.GET,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = BootcampHandler.class,
                    beanMethod = "listarBootcamps",
                    operation = @Operation(
                            operationId = "listarBootcamps",
                            summary = "Listar bootcamps",
                            description = "Retorna una página de bootcamps con sus capacidades y las tecnologías de cada "
                                    + "una. Los empates se ordenan por id. Una página sin resultados responde content vacío.",
                            tags = {TAG_BOOTCAMPS},
                            parameters = {
                                    @Parameter(name = ListadoParametros.PAGE, in = ParameterIn.QUERY,
                                            description = "Número de página, desde 0",
                                            schema = @Schema(type = "integer", minimum = "" + ConsultaBootcamps.PAGINA_MINIMA,
                                                    defaultValue = ListadoParametros.PAGE_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.SIZE, in = ParameterIn.QUERY,
                                            description = "Cantidad de bootcamps por página",
                                            schema = @Schema(type = "integer", minimum = "" + ConsultaBootcamps.TAMANIO_MINIMO,
                                                    maximum = "" + ConsultaBootcamps.TAMANIO_MAXIMO,
                                                    defaultValue = ListadoParametros.SIZE_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.SORT_BY, in = ParameterIn.QUERY,
                                            description = "Campo de orden",
                                            schema = @Schema(type = "string",
                                                    allowableValues = {ListadoParametros.SORT_BY_NOMBRE,
                                                            ListadoParametros.SORT_BY_CANTIDAD_CAPACIDADES},
                                                    defaultValue = ListadoParametros.SORT_BY_POR_DEFECTO)),
                                    @Parameter(name = ListadoParametros.DIRECTION, in = ParameterIn.QUERY,
                                            description = "Sentido del orden",
                                            schema = @Schema(type = "string",
                                                    allowableValues = {ListadoParametros.DIRECTION_ASC,
                                                            ListadoParametros.DIRECTION_DESC},
                                                    defaultValue = ListadoParametros.DIRECTION_POR_DEFECTO))
                            },
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Página de bootcamps",
                                            content = @Content(schema = @Schema(implementation = BootcampPaginaResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Parámetros de página u orden inválidos",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503", description = "ms-capacidad no responde",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = BOOTCAMPS_DETALLE_PATH,
                    method = RequestMethod.GET,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = BootcampHandler.class,
                    beanMethod = "consultarBootcampsPorIds",
                    operation = @Operation(
                            operationId = "consultarBootcampsPorIds",
                            summary = "Consultar bootcamps por ids",
                            description = "Retorna id, nombre, fecha de lanzamiento y duración de los bootcamps encontrados. "
                                    + "Los ids que no existen se omiten; si no hay ninguno, la lista es vacía.",
                            tags = {TAG_BOOTCAMPS},
                            parameters = @Parameter(
                                    name = BootcampHandler.PARAMETRO_IDS,
                                    in = ParameterIn.QUERY,
                                    required = true,
                                    description = "Ids separados por comas",
                                    example = "1,2",
                                    explode = Explode.FALSE,
                                    array = @ArraySchema(schema = @Schema(type = "integer", format = "int64"))),
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Bootcamps encontrados",
                                            content = @Content(array = @ArraySchema(
                                                    schema = @Schema(implementation = BootcampResumenResponse.class)))),
                                    @ApiResponse(responseCode = "400", description = "Parámetro ids ausente, vacío o no numérico",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            })),
            @RouterOperation(
                    path = BOOTCAMP_POR_ID_PATH,
                    method = RequestMethod.DELETE,
                    produces = MediaType.APPLICATION_JSON_VALUE,
                    beanClass = BootcampHandler.class,
                    beanMethod = "eliminarBootcamp",
                    operation = @Operation(
                            operationId = "eliminarBootcamp",
                            summary = "Eliminar un bootcamp",
                            description = "Elimina el bootcamp y las capacidades que solo él usaba, con sus tecnologías. "
                                    + "Las que usan otros bootcamps se conservan. Si ms-capacidad falla, "
                                    + "el bootcamp no se elimina.",
                            tags = {TAG_BOOTCAMPS},
                            parameters = @Parameter(name = BootcampHandler.VARIABLE_ID, in = ParameterIn.PATH,
                                    required = true, description = "Id del bootcamp", example = "1",
                                    schema = @Schema(type = "integer", format = "int64")),
                            responses = {
                                    @ApiResponse(responseCode = "204", description = "Bootcamp eliminado",
                                            content = @Content),
                                    @ApiResponse(responseCode = "400", description = "El id no es numérico",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "404", description = "El bootcamp no existe",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "500", description = "Error interno",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
                                    @ApiResponse(responseCode = "503",
                                            description = "ms-capacidad falló o no respondió a tiempo; el bootcamp se conserva",
                                            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
                            }))
    })
    public RouterFunction<ServerResponse> bootcampRoutes(BootcampHandler bootcampHandler) {
        return RouterFunctions.route()
                .POST(BOOTCAMPS_PATH, bootcampHandler::registrarBootcamp)
                .GET(BOOTCAMPS_PATH, bootcampHandler::listarBootcamps)
                .GET(BOOTCAMPS_DETALLE_PATH, bootcampHandler::consultarBootcampsPorIds)
                .DELETE(BOOTCAMP_POR_ID_PATH, bootcampHandler::eliminarBootcamp)
                .build();
    }
}
