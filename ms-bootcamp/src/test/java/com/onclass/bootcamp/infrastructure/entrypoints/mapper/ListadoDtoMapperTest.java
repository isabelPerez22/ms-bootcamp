package com.onclass.bootcamp.infrastructure.entrypoints.mapper;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ListadoParametros;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ListadoDtoMapperTest {

    private final ListadoDtoMapper mapper = new ListadoDtoMapper();

    @Test
    void toConsulta_conValoresPorDefecto_pideLaPrimeraPaginaDeDiezPorNombreAscendente() {
        // When
        ConsultaBootcamps consulta = mapper.toConsulta(
                ListadoParametros.PAGE_POR_DEFECTO, ListadoParametros.SIZE_POR_DEFECTO,
                ListadoParametros.SORT_BY_POR_DEFECTO, ListadoParametros.DIRECTION_POR_DEFECTO);

        // Then
        assertThat(consulta).isEqualTo(new ConsultaBootcamps(0, 10, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE));
    }

    @ParameterizedTest
    @CsvSource({"nombre, asc, NOMBRE, ASCENDENTE", "cantidadCapacidades, desc, CANTIDAD_CAPACIDADES, DESCENDENTE"})
    void toConsulta_conOrdenPermitido_loTraduceAlDominio(
            String sortBy, String direction, CampoOrden campoOrden, DireccionOrden direccion) {
        assertThat(mapper.toConsulta("0", "10", sortBy, direction))
                .isEqualTo(new ConsultaBootcamps(0, 10, campoOrden, direccion));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1.5", "2147483648"})
    void toConsulta_conNumerosIlegibles_losDejaNulos(String valor) {
        assertThat(mapper.toConsulta(valor, valor, "nombre", "asc"))
                .isEqualTo(new ConsultaBootcamps(null, null, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "NOMBRE", "otro"})
    void toConsulta_conOrdenNoPermitido_loDejaNulo(String valor) {
        assertThat(mapper.toConsulta("0", "10", valor, valor))
                .isEqualTo(new ConsultaBootcamps(0, 10, null, null));
    }
}
