package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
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
    private final TransaccionPort transaccionPort;
    private final ReporteClientPort reporteClientPort;

    @Override
    public Mono<Bootcamp> registrarBootcamp(Bootcamp bootcamp) {
        return Mono.justOrEmpty(bootcamp)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(BootcampUseCase::normalizar)
                .flatMap(BootcampValidator::validar)
                .flatMap(valido -> buscarCapacidadesExistentes(valido.capacidadIds())
                        .flatMap(capacidadesPorId -> guardarYReportar(valido, capacidadesPorId)));
    }

    @Override
    public Mono<Pagina<BootcampDetalle>> listarBootcamps(ConsultaBootcamps consulta) {
        return ConsultaBootcampsValidator.validar(consulta)
                .flatMap(bootcampPersistencePort::findPage)
                .flatMap(pagina -> agregarCapacidades(pagina.contenido()).map(pagina::conContenido));
    }

    @Override
    public Mono<List<BootcampResumen>> consultarBootcampsPorIds(List<Long> ids) {
        return validarIds(ids)
                .flatMap(bootcampPersistencePort::findAllByIds);
    }

    @Override
    public Mono<Void> eliminarBootcamp(Long id) {
        return transaccionPort.ejecutar(verificarQueExiste(id)
                .then(Mono.defer(() -> eliminarConCapacidadesExclusivas(id))));
    }

    private static Mono<List<Long>> validarIds(List<Long> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_IDS));
        }
        return Mono.just(ids);
    }

    private Mono<Void> verificarQueExiste(Long id) {
        return bootcampPersistencePort.existsByIdForUpdate(id)
                .flatMap(existe -> existe
                        ? Mono.empty()
                        : Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND)));
    }

    // Las exclusivas se calculan antes de borrar, porque dependen de las asociaciones.
    // La llamada HTTP va dentro de la transacción a propósito: si falla, el borrado local se revierte.
    private Mono<Void> eliminarConCapacidadesExclusivas(Long id) {
        return bootcampPersistencePort.findCapacidadIdsExclusivas(id)
                .flatMap(exclusivas -> bootcampPersistencePort.deleteById(id)
                        .then(Mono.defer(() -> eliminarCapacidades(exclusivas))));
    }

    private Mono<Void> eliminarCapacidades(List<Long> ids) {
        return ids.isEmpty() ? Mono.empty() : capacidadClientPort.deleteAllByIds(ids);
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

    private Mono<Map<Long, Capacidad>> buscarCapacidadesExistentes(List<Long> ids) {
        return buscarCapacidadesPorId(ids)
                .flatMap(capacidadesPorId -> {
                    List<Long> faltantes = buscarFaltantes(ids, capacidadesPorId.keySet());
                    return faltantes.isEmpty()
                            ? Mono.just(capacidadesPorId)
                            : Mono.error(crearErrorCapacidadesInexistentes(faltantes));
                });
    }

    // save emite el bootcamp después del commit, así que nunca se reporta uno que no quedó registrado
    private Mono<Bootcamp> guardarYReportar(Bootcamp bootcamp, Map<Long, Capacidad> capacidadesPorId) {
        return bootcampPersistencePort.save(bootcamp)
                .doOnNext(guardado -> reporteClientPort.enviarReporte(crearDetalle(guardado, capacidadesPorId)));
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
