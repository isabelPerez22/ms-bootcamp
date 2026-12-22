package com.onclass.bootcamp.domain.model;

import java.util.List;

public record Pagina<T>(List<T> contenido, int numero, int tamanio, long totalElementos) {

    public Pagina {
        contenido = List.copyOf(contenido);
    }

    public long totalPaginas() {
        return (totalElementos + tamanio - 1) / tamanio;
    }

    public <R> Pagina<R> conContenido(List<R> nuevoContenido) {
        return new Pagina<>(nuevoContenido, numero, tamanio, totalElementos);
    }
}
