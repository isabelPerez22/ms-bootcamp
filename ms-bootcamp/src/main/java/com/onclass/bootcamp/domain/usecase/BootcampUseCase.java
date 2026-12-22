package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class BootcampUseCase implements BootcampServicePort {

    private static final String SEPARADOR_IDS = ", ";

    private final BootcampPersistencePort bootcampPersistencePort;
    private final CapacidadClientPort capacidadClientPort;

    @Override
    public Mono<Bootcamp> registrarBootcamp(Bootcamp bootcamp) {
        return Mono.justOrEmpty(bootcamp)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(BootcampUseCase::normalizar)
                .flatMap(BootcampValidator::validar)
                .flatMap(this::verificarCapacidadesExistentes)
                .flatMap(bootcampPersistencePort::save);
    }

    @Override
    public Mono<Pagina<BootcampDetalle>> listarBootcamps(ConsultaBootcamps consulta) {
        return ConsultaBootcampsValidator.validar(consulta)
                .flatMap(bootcampPersistencePort::findPage)
                .flatMap(pagina -> agregarCapacidades(pagina.contenido()).map(pagina::conContenido));
    }

    private static Bootcamp normalizar(Bootcamp bootcamp) {
        return bootcamp.toBuilder()
                .nombre(recortar(bootcamp.nombre()))
                .descripcion(recortar(bootcamp.descripcion()))
                .build();
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }

    private Mono<Bootcamp> verificarCapacidadesExistentes(Bootcamp bootcamp) {
        return capacidadClientPort.findExistingIds(bootcamp.capacidadIds())
                .map(existentes -> buscarFaltantes(bootcamp.capacidadIds(), existentes))
                .flatMap(faltantes -> faltantes.isEmpty()
                        ? Mono.just(bootcamp)
                        : Mono.error(crearErrorCapacidadesInexistentes(faltantes)));
    }

    private static List<Long> buscarFaltantes(List<Long> solicitados, Set<Long> existentes) {
        return solicitados.stream()
                .filter(id -> !existentes.contains(id))
                .toList();
    }

    private static BusinessException crearErrorCapacidadesInexistentes(List<Long> faltantes) {
        String ids = faltantes.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
        return new BusinessException(TechnicalMessage.CAPACIDAD_NOT_FOUND, ids);
    }

    private Mono<List<BootcampDetalle>> agregarCapacidades(List<Bootcamp> bootcamps) {
        return buscarCapacidadesPorId(reunirCapacidadIds(bootcamps))
                .map(capacidadesPorId -> bootcamps.stream()
                        .map(bootcamp -> crearDetalle(bootcamp, capacidadesPorId))
                        .toList());
    }

    private static List<Long> reunirCapacidadIds(List<Bootcamp> bootcamps) {
        return bootcamps.stream()
                .flatMap(bootcamp -> bootcamp.capacidadIds().stream())
                .distinct()
                .toList();
    }

    private Mono<Map<Long, Capacidad>> buscarCapacidadesPorId(List<Long> ids) {
        if (ids.isEmpty()) {
            return Mono.just(Map.of());
        }
        return capacidadClientPort.findAllByIds(ids)
                .map(capacidades -> capacidades.stream()
                        .collect(Collectors.toMap(Capacidad::id, Function.identity())));
    }

    private static BootcampDetalle crearDetalle(Bootcamp bootcamp, Map<Long, Capacidad> capacidadesPorId) {
        List<Capacidad> capacidades = bootcamp.capacidadIds().stream()
                .map(capacidadesPorId::get)
                .filter(Objects::nonNull)
                .toList();
        return new BootcampDetalle(bootcamp.id(), bootcamp.nombre(), bootcamp.descripcion(),
                bootcamp.fechaLanzamiento(), bootcamp.duracionSemanas(), capacidades);
    }
}
