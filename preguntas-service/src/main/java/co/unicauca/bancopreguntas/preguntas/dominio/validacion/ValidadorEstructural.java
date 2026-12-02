package co.unicauca.bancopreguntas.preguntas.dominio.validacion;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Validacion estructural automatica de una pregunta de seleccion multiple (HU03, RF-08 a RF-13).
 * Arma la cadena de reglas ({@link ReglaValidacion}, patron Chain of Responsibility) y devuelve
 * todos los errores encontrados para que el autor los corrija de una sola vez.
 */
public class ValidadorEstructural {

    public static final int LONGITUD_MINIMA_OPCION = 2;
    public static final int LONGITUD_MAXIMA_OPCION = 500;
    public static final List<String> EXPRESIONES_PROHIBIDAS = List.of(
            "todas las anteriores",
            "ninguna de las anteriores");
    static final List<String> LETRAS = List.of("A", "B", "C", "D");

    private final ReglaValidacion cadena;

    public ValidadorEstructural() {
        cadena = new ReglaCamposObligatorios();
        cadena.luego(new ReglaPreguntaDirectaUnica())
                .luego(new ReglaCuatroOpciones())
                .luego(new ReglaExpresionesProhibidas())
                .luego(new ReglaOpcionesDistintas())
                .luego(new ReglaRespuestaCorrectaUnica());
    }

    public List<String> validar(Pregunta pregunta) {
        List<String> errores = new ArrayList<>();
        cadena.validar(pregunta, errores);
        return errores;
    }

    /** Minusculas y sin tildes, para comparar sin importar como se escribio. */
    static String normalizar(String s) {
        String sinTildes = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }
}
