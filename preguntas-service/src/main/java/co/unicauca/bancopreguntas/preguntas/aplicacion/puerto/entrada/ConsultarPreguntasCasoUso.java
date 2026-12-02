package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/** Puerto de entrada HU-3 y HU-6: consultar una pregunta, listar con filtros y ver sus versiones. */
public interface ConsultarPreguntasCasoUso {

    int TAMANO_MAXIMO_PAGINA = 50;

    Pregunta buscar(Long id);

    Pagina<Pregunta> buscar(CriteriosBusqueda criterios, int pagina, int tamano);

    /** Todas las versiones de la pregunta, de la primera a la mas reciente (HU-6). */
    List<Pregunta> versiones(Long id);
}
