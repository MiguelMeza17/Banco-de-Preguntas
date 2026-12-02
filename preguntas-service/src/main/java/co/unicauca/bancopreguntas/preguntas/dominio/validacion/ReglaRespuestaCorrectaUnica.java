package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;
import java.util.Locale;

/** RF-11: existe una unica respuesta correcta y corresponde a una de las cuatro opciones. */
class ReglaRespuestaCorrectaUnica extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        if (p.getOpciones() == null) {
            return;
        }
        String clave = p.getRespuestaCorrecta();
        if (vacio(clave) || !ValidadorEstructural.LETRAS.contains(clave.strip().toUpperCase(Locale.ROOT))) {
            errores.add("Debe indicar una unica respuesta correcta: A, B, C o D (RF-11).");
        }
    }
}
