package co.unicauca.bancopreguntas.preguntas.dominio.modelo;

import java.util.Locale;

/** Resultado final de la revision por pares que recibe el contexto de Autoria. */
public enum Dictamen {
    APROBADA,
    RECHAZADA;

    /** Traduce el texto que llega en el evento; lanza una regla de negocio si es desconocido. */
    public static Dictamen desde(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaNegocioException("Dictamen vacio.");
        }
        try {
            return valueOf(valor.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ReglaNegocioException("Dictamen desconocido: " + valor + ".");
        }
    }
}
