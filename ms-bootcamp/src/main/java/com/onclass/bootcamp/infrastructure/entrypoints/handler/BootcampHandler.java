package com.onclass.bootcamp.infrastructure.entrypoints.handler;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.bootcamp.infrastructure.entrypoints.mapper.BootcampDtoMapper;
import com.onclass.bootcamp.infrastructure.entrypoints.mapper.ListadoDtoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampHandler {

    public static final String VARIABLE_ID = "id";
    public static final String PARAMETRO_IDS = "ids";
    private static final String SIN_IDS = "";

    private final BootcampServicePort bootcampServicePort;
    private final BootcampDtoMapper bootcampDtoMapper;
    private final ListadoDtoMapper listadoDtoMapper;
    private final ErrorHandlerUtil errorHandlerUtil;

    public Mono<ServerResponse> registrarBootcamp(ServerRequest request) {
        return request.bodyToMono(BootcampRequest.class)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(bootcampDtoMapper::toModel)
                .flatMap(bootcampServicePort::registrarBootcamp)
                .doOnNext(bootcamp -> log.info("Bootcamp registrado con id {}", bootcamp.id()))
                .map(bootcampDtoMapper::toResponse)
                .flatMap(BootcampHandler::crearRespuestaCreada)
                .onErrorResume(errorHandlerUtil::handleError);
    }

    public Mono<ServerResponse> listarBootcamps(ServerRequest request) {
        return Mono.fromSupplier(() -> leerConsulta(request))
                .flatMap(bootcampServicePort::listarBootcamps)
                .map(listadoDtoMapper::toResponse)
                .flatMap(BootcampHandler::crearRespuestaOk)
                .onErrorResume(errorHandlerUtil::handleError);
    }

    public Mono<ServerResponse> consultarBootcampsPorIds(ServerRequest request) {
        return leerIds(request)
                .flatMap(bootcampServicePort::consultarBootcampsPorIds)
                .map(listadoDtoMapper::toResumenResponse)
                .flatMap(BootcampHandler::crearRespuestaOk)
                .onErrorResume(errorHandlerUtil::handleError);
    }

    public Mono<ServerResponse> eliminarBootcamp(ServerRequest request) {
        return leerId(request)
                .flatMap(id -> bootcampServicePort.eliminarBootcamp(id)
                        .doOnSuccess(vacio -> log.info("Bootcamp eliminado con id {}", id)))
                .then(Mono.defer(() -> ServerResponse.noContent().build()))
                .onErrorResume(errorHandlerUtil::handleError);
    }

    private static Mono<Long> leerId(ServerRequest request) {
        return Mono.fromSupplier(() -> Long.valueOf(request.pathVariable(VARIABLE_ID)))
                .onErrorMap(NumberFormatException.class, error -> new BusinessException(TechnicalMessage.INVALID_ID));
    }

    private Mono<List<Long>> leerIds(ServerRequest request) {
        return Mono.fromSupplier(() -> listadoDtoMapper.toIds(request.queryParam(PARAMETRO_IDS).orElse(SIN_IDS)));
    }

    private ConsultaBootcamps leerConsulta(ServerRequest request) {
        return listadoDtoMapper.toConsulta(
                request.queryParam(ListadoParametros.PAGE).orElse(ListadoParametros.PAGE_POR_DEFECTO),
                request.queryParam(ListadoParametros.SIZE).orElse(ListadoParametros.SIZE_POR_DEFECTO),
                request.queryParam(ListadoParametros.SORT_BY).orElse(ListadoParametros.SORT_BY_POR_DEFECTO),
                request.queryParam(ListadoParametros.DIRECTION).orElse(ListadoParametros.DIRECTION_POR_DEFECTO));
    }

    private static Mono<ServerResponse> crearRespuestaOk(Object cuerpo) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo);
    }

    private static Mono<ServerResponse> crearRespuestaCreada(BootcampResponse bootcamp) {
        return ServerResponse.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(bootcamp);
    }
}
