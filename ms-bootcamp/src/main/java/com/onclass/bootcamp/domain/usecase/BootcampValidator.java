package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Reglas que debe cumplir un bootcamp. Se reporta la primera que se incumpla, en el orden declarado.
 */
final class BootcampValidator {

    private static final List<Regla> REGLAS = List.of(
            new Regla(TechnicalMessage.INVALID_NOMBRE,
                    bootcamp -> esTextoInvalido(bootcamp.nombre(), Bootcamp.LONGITUD_MAXIMA_NOMBRE)),
            new Regla(TechnicalMessage.INVALID_DESCRIPCION,
                    bootcamp -> esTextoInvalido(bootcamp.descripcion(), Bootcamp.LONGITUD_MAXIMA_DESCRIPCION)),
            new Regla(TechnicalMessage.INVALID_FECHA,
                    bootcamp -> bootcamp.fechaLanzamiento() == null),
            new Regla(TechnicalMessage.INVALID_DURACION,
                    bootcamp -> bootcamp.duracionSemanas() == null
                            || bootcamp.duracionSemanas() < Bootcamp.MINIMO_SEMANAS),
            new Regla(TechnicalMessage.CAPACIDADES_MIN,
                    bootcamp -> bootcamp.capacidadIds().size() < Bootcamp.MINIMO_CAPACIDADES),
            new Regla(TechnicalMessage.CAPACIDADES_MAX,
                    bootcamp -> bootcamp.capacidadIds().size() > Bootcamp.MAXIMO_CAPACIDADES),
            new Regla(TechnicalMessage.INVALID_REQUEST,
                    bootcamp -> bootcamp.capacidadIds().stream().anyMatch(Objects::isNull)),
            new Regla(TechnicalMessage.CAPACIDADES_DUPLICADAS,
                    bootcamp -> tieneRepetidos(bootcamp.capacidadIds())));

    private BootcampValidator() {
    }

    static Mono<Bootcamp> validar(Bootcamp bootcamp) {
        return REGLAS.stream()
                .filter(regla -> regla.seIncumple().test(bootcamp))
                .findFirst()
                .map(regla -> Mono.<Bootcamp>error(new BusinessException(regla.error())))
                .orElseGet(() -> Mono.just(bootcamp));
    }

    private static boolean esTextoInvalido(String valor, int longitudMaxima) {
        return valor == null || valor.isEmpty() || valor.length() > longitudMaxima;
    }

    private static boolean tieneRepetidos(List<Long> ids) {
        return new HashSet<>(ids).size() < ids.size();
    }

    private record Regla(TechnicalMessage error, Predicate<Bootcamp> seIncumple) {
    }
}
