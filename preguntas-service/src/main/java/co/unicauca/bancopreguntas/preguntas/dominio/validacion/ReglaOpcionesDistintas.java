package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** RF-13: los distractores deben ser plausibles y distintos entre si. */
class ReglaOpcionesDistintas extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        if (p.getOpciones() == null) {
            return;
        }
        List<String> opciones = p.getOpciones().comoLista();
        Set<String> distintas = new HashSet<>();
        for (int i = 0; i < opciones.size(); i++) {
            if (vacio(opciones.get(i))) {
                continue;
            }
            if (!distintas.add(ValidadorEstructural.normalizar(opciones.get(i)))) {
                errores.add("Las opciones no pueden repetirse (la opcion " + ValidadorEstructural.LETRAS.get(i)
                        + " esta duplicada).");
            }
        }
    }
}
