package com.onclass.bootcamp.infrastructure.entrypoints.mapper;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampDetalleResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampPaginaResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.CapacidadResponse;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ListadoParametros;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.TecnologiaResponse;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ListadoDtoMapper {

    private static final Map<String, CampoOrden> CAMPOS_ORDEN = Map.of(
            ListadoParametros.SORT_BY_NOMBRE, CampoOrden.NOMBRE,
            ListadoParametros.SORT_BY_CANTIDAD_CAPACIDADES, CampoOrden.CANTIDAD_CAPACIDADES);
    private static final Map<String, DireccionOrden> DIRECCIONES = Map.of(
            ListadoParametros.DIRECTION_ASC, DireccionOrden.ASCENDENTE,
            ListadoParametros.DIRECTION_DESC, DireccionOrden.DESCENDENTE);

    /**
     * Los valores que no se reconocen quedan nulos; el dominio decide cómo rechazarlos.
     */
    public ConsultaBootcamps toConsulta(String page, String size, String sortBy, String direction) {
        return new ConsultaBootcamps(
                toEntero(page), toEntero(size), CAMPOS_ORDEN.get(sortBy), DIRECCIONES.get(direction));
    }

    public BootcampPaginaResponse toResponse(Pagina<BootcampDetalle> pagina) {
        return new BootcampPaginaResponse(
                pagina.contenido().stream().map(ListadoDtoMapper::toBootcampResponse).toList(),
                pagina.numero(), pagina.tamanio(), pagina.totalElementos(), pagina.totalPaginas());
    }

    private static BootcampDetalleResponse toBootcampResponse(BootcampDetalle bootcamp) {
        return new BootcampDetalleResponse(
                bootcamp.id(), bootcamp.nombre(), bootcamp.descripcion(),
                bootcamp.fechaLanzamiento(), bootcamp.duracionSemanas(),
                bootcamp.capacidades().stream().map(ListadoDtoMapper::toCapacidadResponse).toList());
    }

    private static CapacidadResponse toCapacidadResponse(Capacidad capacidad) {
        return new CapacidadResponse(
                capacidad.id(), capacidad.nombre(),
                capacidad.tecnologias().stream().map(ListadoDtoMapper::toTecnologiaResponse).toList());
    }

    private static TecnologiaResponse toTecnologiaResponse(Tecnologia tecnologia) {
        return new TecnologiaResponse(tecnologia.id(), tecnologia.nombre());
    }

    private static Integer toEntero(String valor) {
        try {
            return Integer.valueOf(valor);
        } catch (NumberFormatException error) {
            return null;
        }
    }
}
