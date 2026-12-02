package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;

import java.util.List;
import java.util.function.Function;

/** Pagina de resultados con un formato estable para el cliente (pagina base 0). */
public record PaginaResponse<T>(
        List<T> contenido,
        int pagina,
        int tamano,
        long totalElementos,
        int totalPaginas
) {
    public static <E, T> PaginaResponse<T> from(Pagina<E> page, Function<E, T> mapeo) {
        return new PaginaResponse<>(page.contenido().stream().map(mapeo).toList(),
                page.pagina(), page.tamano(), page.totalElementos(), page.totalPaginas());
    }
}
