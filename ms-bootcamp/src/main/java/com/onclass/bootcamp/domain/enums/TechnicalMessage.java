package com.onclass.bootcamp.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TechnicalMessage {

    INVALID_REQUEST("BOO-400", "La solicitud no es válida", 400),
    BOOTCAMP_ALREADY_EXISTS("BOO-409", "El bootcamp ya existe", 409),
    INVALID_NOMBRE("BOO-400-1", "El nombre es obligatorio y máximo 50 caracteres", 400),
    INVALID_DESCRIPCION("BOO-400-2", "La descripción es obligatoria y máximo 90 caracteres", 400),
    CAPACIDADES_MIN("BOO-400-3", "El bootcamp debe tener mínimo 1 capacidad", 400),
    CAPACIDADES_MAX("BOO-400-4", "El bootcamp puede tener máximo 4 capacidades", 400),
    CAPACIDADES_DUPLICADAS("BOO-400-5", "No se permiten capacidades repetidas", 400),
    INVALID_FECHA("BOO-400-6", "La fecha de lanzamiento es obligatoria y debe ser válida, con formato AAAA-MM-DD", 400),
    INVALID_DURACION("BOO-400-7", "La duración en semanas es obligatoria y debe ser un entero mayor que 0", 400),
    INVALID_PAGINACION("BOO-400-8", "page debe ser mínimo 0 y size debe estar entre 1 y 50", 400),
    INVALID_ORDEN("BOO-400-9", "sortBy admite nombre o cantidadCapacidades y direction admite asc o desc", 400),
    INVALID_ID("BOO-400-10", "El id del bootcamp debe ser numérico", 400),
    INVALID_IDS("BOO-400-11", "El parámetro ids es obligatorio y solo admite números separados por comas", 400),
    CAPACIDAD_NOT_FOUND("BOO-404-1", "Una o más capacidades no existen", 404),
    BOOTCAMP_NOT_FOUND("BOO-404-2", "Bootcamp no encontrado", 404),
    CAPACIDAD_SERVICE_ERROR("BOO-503-1", "Error al comunicarse con el servicio de capacidad", 503),
    REPORTE_SERVICE_ERROR("BOO-503-2", "Error al comunicarse con el servicio de reporte", 503),
    INTERNAL_ERROR("BOO-500", "Error interno del servicio", 500);

    private final String code;
    private final String message;
    private final int httpStatus;
}
