package com.onclass.bootcamp.infrastructure.entrypoints.router;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ErrorResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.handler.BootcampHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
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
    private static final String TAG_BOOTCAMPS = "Bootcamps";

    @Bean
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
                    }))
    public RouterFunction<ServerResponse> bootcampRoutes(BootcampHandler bootcampHandler) {
        return RouterFunctions.route()
                .POST(BOOTCAMPS_PATH, bootcampHandler::registrarBootcamp)
                .build();
    }
}
