package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/** RF-12: ningun distractor puede ser "Todas las anteriores" ni "Ninguna de las anteriores". */
class ReglaExpresionesProhibidas extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        if (p.getOpciones() == null) {
            return;
        }
        List<String> opciones = p.getOpciones().comoLista();
        for (int i = 0; i < opciones.size(); i++) {
            if (vacio(opciones.get(i))) {
                continue;
            }
            String normalizada = ValidadorEstructural.normalizar(opciones.get(i));
            for (String prohibida : ValidadorEstructural.EXPRESIONES_PROHIBIDAS) {
                if (normalizada.contains(prohibida)) {
                    errores.add("La opcion " + ValidadorEstructural.LETRAS.get(i)
                            + " usa la expresion prohibida \"" + prohibida + "\" (RF-12).");
                }
            }
        }
    }
}
