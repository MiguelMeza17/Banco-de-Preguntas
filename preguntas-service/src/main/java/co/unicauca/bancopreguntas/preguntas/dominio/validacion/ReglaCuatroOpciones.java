package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/** RF-10 y RF-13: exactamente cuatro opciones, ninguna vacia y con longitud razonable. */
class ReglaCuatroOpciones extends ReglaValidacion {

    @Override
    protected void revisar(Pregunta p, List<String> errores) {
        if (p.getOpciones() == null) {
            errores.add("Debe definir exactamente cuatro opciones de respuesta (RF-10).");
            return;
        }
        List<String> opciones = p.getOpciones().comoLista();
        for (int i = 0; i < opciones.size(); i++) {
            String letra = ValidadorEstructural.LETRAS.get(i);
            String opcion = opciones.get(i);
            if (vacio(opcion)) {
                errores.add("La opcion " + letra + " no puede estar vacia (RF-10).");
                continue;
            }
            int largo = opcion.strip().length();
            if (largo < ValidadorEstructural.LONGITUD_MINIMA_OPCION || largo > ValidadorEstructural.LONGITUD_MAXIMA_OPCION) {
                errores.add("La opcion " + letra + " debe tener entre " + ValidadorEstructural.LONGITUD_MINIMA_OPCION
                        + " y " + ValidadorEstructural.LONGITUD_MAXIMA_OPCION + " caracteres (RF-13).");
            }
        }
    }
}
