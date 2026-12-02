package co.unicauca.bancopreguntas.preguntas.dominio.puerto;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.Optional;

/**
 * Puerto de salida (arquitectura hexagonal): coleccion de preguntas tal como la ve el dominio.
 * No menciona JPA, SQL ni Spring Data; el adaptador de persistencia lo implementa.
 */
public interface RepositorioPreguntas {

    /** Guarda la pregunta y la devuelve con su identificador asignado. */
    Pregunta guardar(Pregunta pregunta);

    Optional<Pregunta> buscarPorId(Long id);

    /** Consulta paginada con filtros opcionales (RF-07); ordena de la mas reciente a la mas antigua. */
    Pagina<Pregunta> buscar(CriteriosBusqueda criterios, int pagina, int tamano);

    /** La version que se saco a partir de la pregunta indicada, si existe (HU-6). */
    Optional<Pregunta> buscarVersionSiguiente(Long versionAnteriorId);
}
