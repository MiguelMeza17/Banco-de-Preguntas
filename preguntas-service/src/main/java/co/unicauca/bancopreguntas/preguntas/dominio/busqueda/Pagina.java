package co.unicauca.bancopreguntas.preguntas.dominio.busqueda;

import java.util.List;
import java.util.function.Function;

/** Pagina de resultados independiente de Spring Data (pagina base 0). */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long totalElementos, int totalPaginas) {

    public Pagina {
        contenido = List.copyOf(contenido);
    }

    public <R> Pagina<R> map(Function<T, R> mapeo) {
        return new Pagina<>(contenido.stream().map(mapeo).toList(), pagina, tamano, totalElementos, totalPaginas);
    }
}
