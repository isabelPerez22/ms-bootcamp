package com.onclass.bootcamp.infrastructure.entrypoints.handler;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.mapper.BootcampDtoMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampHandler {

    private final BootcampServicePort bootcampServicePort;
    private final BootcampDtoMapper bootcampDtoMapper;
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

    private static Mono<ServerResponse> crearRespuestaCreada(BootcampResponse bootcamp) {
        return ServerResponse.status(HttpStatus.CREATED)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(bootcamp);
    }
}
