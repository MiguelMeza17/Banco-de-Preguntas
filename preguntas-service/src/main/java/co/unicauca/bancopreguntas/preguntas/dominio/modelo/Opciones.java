package co.unicauca.bancopreguntas.preguntas.dominio.modelo;

import java.util.Arrays;
import java.util.List;

/**
 * Objeto de valor (DDD): las cuatro opciones de respuesta de una pregunta de seleccion multiple
 * (RF-05, RF-10). Es inmutable y se compara por su contenido, no por identidad.
 */
public record Opciones(String opcionA, String opcionB, String opcionC, String opcionD) {

    /** Opciones en orden A, B, C, D (puede contener nulos si no se diligenciaron). */
    public List<String> comoLista() {
        return Arrays.asList(opcionA, opcionB, opcionC, opcionD);
    }

    public String getOpcionA() {
        return opcionA;
    }

    public String getOpcionB() {
        return opcionB;
    }

    public String getOpcionC() {
        return opcionC;
    }

    public String getOpcionD() {
        return opcionD;
    }
}
