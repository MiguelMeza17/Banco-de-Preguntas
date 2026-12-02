package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/** RF-05 y RF-08: todos los campos de la pregunta son obligatorios, en especial el contexto. */
class ReglaCamposObligatorios extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        obligatorio(p.getTitulo(), "El titulo es obligatorio.", errores);
        obligatorio(p.getContexto(), "El contexto es obligatorio (RF-08).", errores);
        obligatorio(p.getEnunciado(), "La pregunta directa es obligatoria (RF-09).", errores);
        obligatorio(p.getJustificacion(), "La justificacion de la respuesta es obligatoria.", errores);
        obligatorio(p.getBibliografia(), "La bibliografia es obligatoria.", errores);
        obligatorio(p.getCompetencia(), "La competencia es obligatoria.", errores);
        obligatorio(p.getTema(), "El tema es obligatorio.", errores);
        obligatorio(p.getSubtema(), "El subtema es obligatorio.", errores);
        if (p.getDificultad() == null) {
            errores.add("El nivel de dificultad es obligatorio.");
        }
    }

    private static void obligatorio(String valor, String mensaje, List<String> errores) {
        if (vacio(valor)) {
            errores.add(mensaje);
        }
    }
}
