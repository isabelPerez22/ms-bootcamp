package com.onclass.bootcamp.infrastructure.entrypoints.dto;

/** Contrato de los parámetros del listado. Son textos constantes para usarlos también en Swagger. */
public final class ListadoParametros {

    public static final String PAGE = "page";
    public static final String SIZE = "size";
    public static final String SORT_BY = "sortBy";
    public static final String DIRECTION = "direction";

    public static final String SORT_BY_NOMBRE = "nombre";
    public static final String SORT_BY_CANTIDAD_CAPACIDADES = "cantidadCapacidades";
    public static final String DIRECTION_ASC = "asc";
    public static final String DIRECTION_DESC = "desc";

    public static final String PAGE_POR_DEFECTO = "0";
    public static final String SIZE_POR_DEFECTO = "10";
    public static final String SORT_BY_POR_DEFECTO = SORT_BY_NOMBRE;
    public static final String DIRECTION_POR_DEFECTO = DIRECTION_ASC;

    private ListadoParametros() {
    }
}
