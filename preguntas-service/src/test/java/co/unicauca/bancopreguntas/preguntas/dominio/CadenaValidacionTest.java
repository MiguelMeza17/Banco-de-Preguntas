package co.unicauca.bancopreguntas.preguntas.dominio;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.validacion.ReglaValidacion;
import co.unicauca.bancopreguntas.preguntas.dominio.validacion.ValidadorEstructural;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Chain of Responsibility de la validacion estructural (HU03). */
class CadenaValidacionTest {

    @Test
    void unaPreguntaValidaPasaTodaLaCadenaSinErrores() {
        assertThat(new ValidadorEstructural().validar(PreguntasDePrueba.pregunta())).isEmpty();
    }

    @Test
    void laCadenaRecorreTodosLosEslabonesAunqueHayaErrores() {
        List<String> visitados = new ArrayList<>();
        ReglaValidacion primera = regla("uno", visitados, true);
        primera.luego(regla("dos", visitados, true)).luego(regla("tres", visitados, false));

        List<String> errores = new ArrayList<>();
        primera.validar(PreguntasDePrueba.pregunta(), errores);

        assertThat(visitados).containsExactly("uno", "dos", "tres");
        assertThat(errores).containsExactly("error uno", "error dos");
    }

    @Test
    void luegoDevuelveElEslabonAgregadoParaEncadenar() {
        ReglaValidacion a = regla("a", new ArrayList<>(), false);
        ReglaValidacion b = regla("b", new ArrayList<>(), false);

        assertThat(a.luego(b)).isSameAs(b);
    }

    private static ReglaValidacion regla(String nombre, List<String> visitados, boolean falla) {
        return new ReglaValidacion() {
            @Override
            protected void revisar(Pregunta pregunta, List<String> errores) {
                visitados.add(nombre);
                if (falla) {
                    errores.add("error " + nombre);
                }
            }
        };
    }
}
