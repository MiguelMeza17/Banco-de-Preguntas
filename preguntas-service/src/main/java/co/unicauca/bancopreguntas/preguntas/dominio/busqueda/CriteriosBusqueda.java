package co.unicauca.bancopreguntas.preguntas.dominio.busqueda;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;

/**
 * Filtros opcionales de la consulta de preguntas (RF-07). Un campo nulo o vacio significa
 * "no filtrar por este criterio".
 */
public record CriteriosBusqueda(
        Long autorId,
        CodigoEstado estado,
        String tema,
        String competencia,
        Dificultad dificultad,
        String texto
) {
    public static CriteriosBusqueda vacios() {
        return new CriteriosBusqueda(null, null, null, null, null, null);
    }

    /** Copia con el estado fijado (por ejemplo, estudiantes y docentes solo ven publicadas). */
    public CriteriosBusqueda conEstado(CodigoEstado nuevoEstado) {
        return new CriteriosBusqueda(autorId, nuevoEstado, tema, competencia, dificultad, texto);
    }

    public static boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }
}
