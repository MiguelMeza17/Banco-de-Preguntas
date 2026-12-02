package co.unicauca.bancopreguntas.preguntas.dominio;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCambioDeEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import org.junit.jupiter.api.Test;

import static co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba.AUTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** HU-6 en el dominio: version mejorada con el patron Prototype y sin borrar la anterior (RNF-16). */
class VersionMejoradaTest {

    @Test
    void laVersionMejoradaEsUnaCopiaEnBorradorEnlazadaALaAnterior() {
        Pregunta rechazada = PreguntasDePrueba.guardada(10L, CodigoEstado.RECHAZADA);

        Pregunta nueva = rechazada.crearVersionMejorada(AUTOR, null);

        assertThat(nueva.getId()).isNull();
        assertThat(nueva.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
        assertThat(nueva.getVersion()).isEqualTo(2);
        assertThat(nueva.getVersionAnteriorId()).isEqualTo(10L);
        assertThat(nueva.esVersionMejorada()).isTrue();
        assertThat(nueva.getAutorId()).isEqualTo(AUTOR);
        assertThat(nueva.getTitulo()).isEqualTo(rechazada.getTitulo());
        assertThat(nueva.getOpciones()).isEqualTo(rechazada.getOpciones());
    }

    @Test
    void laVersionAnteriorSeArchivaNoSeBorra() {
        Pregunta rechazada = PreguntasDePrueba.guardada(10L, CodigoEstado.RECHAZADA);

        rechazada.crearVersionMejorada(AUTOR, null);

        assertThat(rechazada.getEstado()).isEqualTo(CodigoEstado.ARCHIVADA);
        assertThat(rechazada.extraerEventos()).singleElement()
                .isInstanceOfSatisfying(PreguntaCambioDeEstado.class,
                        e -> assertThat(e.estadoNuevo()).isEqualTo("ARCHIVADA"));
    }

    @Test
    void elContenidoMejoradoReemplazaAlCopiado() {
        Pregunta rechazada = PreguntasDePrueba.guardada(10L, CodigoEstado.RECHAZADA);
        Pregunta corregida = PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                "Probabilidad", "Razonamiento cuantitativo", "ALTA", "Titulo corregido"));

        Pregunta nueva = rechazada.crearVersionMejorada(AUTOR, corregida);

        assertThat(nueva.getTitulo()).isEqualTo("Titulo corregido");
        assertThat(nueva.getTema()).isEqualTo("Probabilidad");
        assertThat(nueva.getVersionAnteriorId()).isEqualTo(10L);
    }

    @Test
    void soloElAutorSacaUnaVersionMejorada() {
        Pregunta rechazada = PreguntasDePrueba.guardada(10L, CodigoEstado.RECHAZADA);

        assertThatThrownBy(() -> rechazada.crearVersionMejorada(99L, null))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("autor");
        assertThat(rechazada.getEstado()).isEqualTo(CodigoEstado.RECHAZADA);
    }

    @Test
    void soloSeMejoraUnaPreguntaRechazada() {
        for (CodigoEstado estado : new CodigoEstado[]{CodigoEstado.BORRADOR, CodigoEstado.EN_REVISION,
                CodigoEstado.APROBADA, CodigoEstado.PUBLICADA}) {
            Pregunta p = PreguntasDePrueba.guardada(10L, estado);
            assertThatThrownBy(() -> p.crearVersionMejorada(AUTOR, null))
                    .as("desde %s", estado)
                    .isInstanceOf(ReglaNegocioException.class)
                    .hasMessageContaining("Rechazada");
        }
    }

    @Test
    void cadaVersionSuma1AlNumero() {
        Pregunta v1 = PreguntasDePrueba.guardada(10L, CodigoEstado.RECHAZADA);
        Pregunta v2 = v1.crearVersionMejorada(AUTOR, null);

        assertThat(v2.getVersion()).isEqualTo(v1.getVersion() + 1);
    }
}
