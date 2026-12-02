package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.util.List;

/**
 * Patron Chain of Responsibility (GoF, comportamiento). Cada regla de la validacion estructural
 * (HU03, RF-08 a RF-13) es un eslabon: revisa lo suyo, agrega sus errores y pasa la pregunta al
 * siguiente. A diferencia de la cadena clasica no se detiene en el primer error, porque el autor
 * necesita ver todos los problemas de una vez.
 * <p>
 * Agregar un criterio nuevo de calidad (RNF-13) es escribir otra subclase y enlazarla en
 * {@link ValidadorEstructural}; ninguna regla existente cambia.
 */
public abstract class ReglaValidacion {

    private ReglaValidacion siguiente;

    /** Enlaza la siguiente regla y la devuelve para encadenar con fluidez. */
    public ReglaValidacion luego(ReglaValidacion siguiente) {
        this.siguiente = siguiente;
        return siguiente;
    }

    public final void validar(Pregunta pregunta, List<String> errores) {
        revisar(pregunta, errores);
        if (siguiente != null) {
            siguiente.validar(pregunta, errores);
        }
    }

    /** Aplica esta regla y agrega a {@code errores} lo que encuentre. */
    protected abstract void revisar(Pregunta pregunta, List<String> errores);

    protected static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
