package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/** RF-09: debe existir una unica pregunta directa (a lo sumo un signo de interrogacion de cierre). */
class ReglaPreguntaDirectaUnica extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        if (p.getEnunciado() != null && p.getEnunciado().chars().filter(c -> c == '?').count() > 1) {
            errores.add("Debe existir una unica pregunta directa (RF-09).");
        }
    }
}
