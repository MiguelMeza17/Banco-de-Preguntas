package co.unicauca.bancopreguntas.revision.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Progreso de la revision por pares y dictamen final (correccion T11.1). */
class ProgresoRevisionTest {

    private static Revision evaluada(long revisor, EstadoRevision resultado) {
        Revision r = new Revision(1L, revisor);
        r.evaluar(revisor, resultado, resultado == EstadoRevision.RECHAZADA ? "Ambigua" : null);
        return r;
    }

    @Test
    void conUnSoloRevisorQueApruebaLaPreguntaQuedaAprobada() {
        ProgresoRevision p = ProgresoRevision.de(List.of(evaluada(3, EstadoRevision.APROBADA)));

        assertThat(p.completa()).isTrue();
        assertThat(p.dictamenFinal()).isEqualTo("APROBADA");
        assertThat(p.pendientes()).isZero();
    }

    @Test
    void mientrasFalteUnRevisorNoHayDictamenYSeIndicaCuantosFaltan() {
        ProgresoRevision p = ProgresoRevision.de(List.of(evaluada(3, EstadoRevision.APROBADA), new Revision(1L, 4L)));

        assertThat(p.completa()).isFalse();
        assertThat(p.dictamenFinal()).isNull();
        assertThat(p.asignados()).isEqualTo(2);
        assertThat(p.evaluados()).isEqualTo(1);
        assertThat(p.pendientes()).isEqualTo(1);
    }

    @Test
    void bastaUnRechazoParaQueElDictamenFinalSeaRechazada() {
        ProgresoRevision p = ProgresoRevision.de(List.of(
                evaluada(3, EstadoRevision.APROBADA), evaluada(4, EstadoRevision.RECHAZADA)));

        assertThat(p.dictamenFinal()).isEqualTo("RECHAZADA");
    }

    @Test
    void sinRevisoresNoHayDictamen() {
        ProgresoRevision p = ProgresoRevision.de(List.of());

        assertThat(p.completa()).isFalse();
        assertThat(p.asignados()).isZero();
    }
}
