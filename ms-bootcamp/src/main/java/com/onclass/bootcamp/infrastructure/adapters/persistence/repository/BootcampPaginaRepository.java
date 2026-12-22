package com.onclass.bootcamp.infrastructure.adapters.persistence.repository;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

/**
 * Consulta con ORDER BY variable, que un repositorio declarativo no permite.
 * El orden solo sale de fragmentos fijos; los demás valores se enlazan como parámetros.
 */
@Repository
@RequiredArgsConstructor
public class BootcampPaginaRepository {

    private static final String PARAMETRO_LIMITE = "limite";
    private static final String PARAMETRO_DESPLAZAMIENTO = "desplazamiento";
    private static final String CONSULTA_PAGINA = """
            SELECT b.id, b.nombre, b.descripcion, b.fecha_lanzamiento, b.duracion_semanas
            FROM bootcamps b
            LEFT JOIN bootcamp_capacidad bc ON bc.bootcamp_id = b.id
            GROUP BY b.id, b.nombre, b.descripcion, b.fecha_lanzamiento, b.duracion_semanas
            ORDER BY %s %s, b.id ASC
            LIMIT :limite OFFSET :desplazamiento
            """;

    private final DatabaseClient databaseClient;

    public Flux<BootcampEntity> findPage(ConsultaBootcamps consulta) {
        String sql = CONSULTA_PAGINA.formatted(aColumna(consulta.campoOrden()), aSentido(consulta.direccion()));
        return databaseClient.sql(sql)
                .bind(PARAMETRO_LIMITE, consulta.tamanio())
                .bind(PARAMETRO_DESPLAZAMIENTO, consulta.desplazamiento())
                .mapProperties(BootcampEntity.class)
                .all();
    }

    private static String aColumna(CampoOrden campoOrden) {
        return switch (campoOrden) {
            case NOMBRE -> "b.nombre";
            case CANTIDAD_CAPACIDADES -> "COUNT(bc.capacidad_id)";
        };
    }

    private static String aSentido(DireccionOrden direccion) {
        return switch (direccion) {
            case ASCENDENTE -> "ASC";
            case DESCENDENTE -> "DESC";
        };
    }
}
