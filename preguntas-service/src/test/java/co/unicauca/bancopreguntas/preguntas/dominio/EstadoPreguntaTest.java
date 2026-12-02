package co.unicauca.bancopreguntas.preguntas.dominio;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCambioDeEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dictamen;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.TransicionInvalidaException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba.AUTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Patron State: transiciones validas e invalidas del ciclo de vida (RF-14, RF-15). */
class EstadoPreguntaTest {

    private static final Long ADMIN = 1L;

    private Pregunta enEstado(CodigoEstado estado) {
        Pregunta p = PreguntasDePrueba.pregunta();
        switch (estado) {
            case BORRADOR -> { }
            case PENDIENTE_REVISION -> p.enviarARevision(AUTOR);
            case EN_REVISION -> { p.enviarARevision(AUTOR); p.iniciarRevision(); }
            case APROBADA -> { p.enviarARevision(AUTOR); p.iniciarRevision(); p.aprobar(); }
            case RECHAZADA -> { p.enviarARevision(AUTOR); p.iniciarRevision(); p.rechazar(); }
            case PUBLICADA -> { p.enviarARevision(AUTOR); p.iniciarRevision(); p.aprobar(); p.publicar(ADMIN); }
            case ARCHIVADA -> p.archivar(AUTOR);
        }
        assertThat(p.getEstado()).isEqualTo(estado);
        return p;
    }

    @Test
    void unaPreguntaNuevaNaceEnBorradorVersionUnoYEsEditable() {
        Pregunta p = PreguntasDePrueba.pregunta();

        assertThat(p.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
        assertThat(p.getVersion()).isEqualTo(1);
        assertThat(p.esVersionMejorada()).isFalse();
        assertThat(p.comportamiento().permiteEdicion()).isTrue();
    }

    @Test
    void flujoCompletoHastaPublicarYArchivar() {
        Pregunta p = enEstado(CodigoEstado.PUBLICADA);

        p.archivar(ADMIN);

        assertThat(p.getEstado()).isEqualTo(CodigoEstado.ARCHIVADA);
    }

    @Test
    void elDictamenAprobadoDejaLaPreguntaAprobada() {
        Pregunta p = enEstado(CodigoEstado.EN_REVISION);

        p.registrarDictamen(Dictamen.APROBADA);

        assertThat(p.getEstado()).isEqualTo(CodigoEstado.APROBADA);
    }

    @Test
    void elDictamenRechazadoDejaLaPreguntaRechazada() {
        Pregunta p = enEstado(CodigoEstado.EN_REVISION);

        p.registrarDictamen(Dictamen.RECHAZADA);

        assertThat(p.getEstado()).isEqualTo(CodigoEstado.RECHAZADA);
    }

    @Test
    void unDictamenNuloEsUnaReglaIncumplida() {
        Pregunta p = enEstado(CodigoEstado.EN_REVISION);

        assertThatThrownBy(() -> p.registrarDictamen(null)).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void unaRechazadaVuelveABorradorParaCorregirse() {
        Pregunta p = enEstado(CodigoEstado.RECHAZADA);

        p.devolverABorrador(AUTOR);

        assertThat(p.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
        assertThat(p.comportamiento().permiteEdicion()).isTrue();
    }

    @Test
    void soloElAutorPuedeEnviarARevision() {
        Pregunta p = PreguntasDePrueba.pregunta();

        assertThatThrownBy(() -> p.enviarARevision(99L))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("autor");
        assertThat(p.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
    }

    @Test
    void noSePuedeAprobarSinPasarPorRevision() {
        assertThatThrownBy(() -> enEstado(CodigoEstado.BORRADOR).aprobar())
                .isInstanceOf(TransicionInvalidaException.class);
        assertThatThrownBy(() -> enEstado(CodigoEstado.PENDIENTE_REVISION).aprobar())
                .isInstanceOf(TransicionInvalidaException.class);
    }

    @Test
    void noSePuedePublicarUnaPreguntaSinAprobar() {
        for (CodigoEstado estado : new CodigoEstado[]{CodigoEstado.BORRADOR, CodigoEstado.PENDIENTE_REVISION,
                CodigoEstado.EN_REVISION, CodigoEstado.RECHAZADA}) {
            assertThatThrownBy(() -> enEstado(estado).publicar(ADMIN))
                    .as("publicar desde %s", estado)
                    .isInstanceOf(TransicionInvalidaException.class);
        }
    }

    @Test
    void noSePuedeEnviarDosVecesARevision() {
        Pregunta p = enEstado(CodigoEstado.PENDIENTE_REVISION);

        assertThatThrownBy(() -> p.enviarARevision(AUTOR))
                .isInstanceOf(TransicionInvalidaException.class)
                .hasMessageContaining("Pendiente de revision");
    }

    @Test
    void archivadaEsUnEstadoFinal() {
        Pregunta p = enEstado(CodigoEstado.ARCHIVADA);

        assertThatThrownBy(() -> p.publicar(ADMIN)).isInstanceOf(TransicionInvalidaException.class);
        assertThatThrownBy(() -> p.enviarARevision(AUTOR)).isInstanceOf(TransicionInvalidaException.class);
        assertThatThrownBy(() -> p.archivar(AUTOR)).isInstanceOf(TransicionInvalidaException.class);
    }

    @Test
    void soloSeEditaEnBorrador() {
        Pregunta cambios = PreguntasDePrueba.pregunta();
        Pregunta pendiente = enEstado(CodigoEstado.PENDIENTE_REVISION);

        assertThatThrownBy(() -> pendiente.actualizarContenido(cambios, AUTOR))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Borrador");
    }

    @Test
    void soloElAutorEdita() {
        Pregunta p = PreguntasDePrueba.pregunta();

        assertThatThrownBy(() -> p.actualizarContenido(PreguntasDePrueba.pregunta(), 99L))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("autor");
    }

    @Test
    void editarEnBorradorReemplazaElContenido() {
        Pregunta p = PreguntasDePrueba.pregunta();
        Pregunta cambios = PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                "Algebra", "Razonamiento cuantitativo", "ALTA", "Nuevo titulo"));

        p.actualizarContenido(cambios, AUTOR);

        assertThat(p.getTitulo()).isEqualTo("Nuevo titulo");
        assertThat(p.getTema()).isEqualTo("Algebra");
        assertThat(p.getDificultad()).isEqualTo(Dificultad.ALTA);
        assertThat(p.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
    }

    @Test
    void cadaTransicionDeUnaPreguntaGuardadaRegistraUnEventoDeDominio() {
        Pregunta p = PreguntasDePrueba.guardada(7L, CodigoEstado.BORRADOR);

        p.enviarARevision(AUTOR);
        p.iniciarRevision();
        List<EventoDominio> eventos = p.extraerEventos();

        assertThat(eventos).hasSize(2).allMatch(e -> e instanceof PreguntaCambioDeEstado);
        PreguntaCambioDeEstado primero = (PreguntaCambioDeEstado) eventos.get(0);
        assertThat(primero.preguntaId()).isEqualTo(7L);
        assertThat(primero.usuarioId()).isEqualTo(AUTOR);
        assertThat(primero.estadoAnterior()).isEqualTo("BORRADOR");
        assertThat(primero.estadoNuevo()).isEqualTo("PENDIENTE_REVISION");
        assertThat(((PreguntaCambioDeEstado) eventos.get(1)).usuarioId()).isNull();
        assertThat(p.extraerEventos()).as("extraer vacia la lista").isEmpty();
    }

    @Test
    void unaPreguntaSinGuardarNoRegistraEventosPorqueNoTieneId() {
        Pregunta p = PreguntasDePrueba.pregunta();

        p.enviarARevision(AUTOR);

        assertThat(p.extraerEventos()).isEmpty();
    }

    @Test
    void reconstituirExigeIdYEstado() {
        assertThatThrownBy(() -> new Pregunta.Builder().titulo("x").reconstituir())
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void reconstituirConservaEstadoYVersion() {
        Pregunta p = PreguntasDePrueba.guardada(3L, CodigoEstado.APROBADA);

        assertThat(p.getId()).isEqualTo(3L);
        assertThat(p.getEstado()).isEqualTo(CodigoEstado.APROBADA);
        assertThat(p.getVersion()).isEqualTo(1);
    }
}
