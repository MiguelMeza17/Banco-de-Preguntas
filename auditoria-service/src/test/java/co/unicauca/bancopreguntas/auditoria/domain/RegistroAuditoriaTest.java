package co.unicauca.bancopreguntas.auditoria.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistroAuditoriaTest {

    @Test
    void exigeTipoYDescripcion() {
        assertThatThrownBy(() -> new RegistroAuditoria(" ", "AUTORIA", 1L, 2L, "x", null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RegistroAuditoria("PreguntaCreada", "AUTORIA", 1L, 2L, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void sinFechaDelHechoUsaLaDeRegistroYSinContextoQuedaDesconocido() {
        RegistroAuditoria r = new RegistroAuditoria("X", null, null, null, "Algo paso", null, null);

        assertThat(r.getOcurridoEn()).isEqualTo(r.getRegistradoEn());
        assertThat(r.getContextoOrigen()).isEqualTo("DESCONOCIDO");
        assertThat(r.esAccionDelSistema()).isTrue();
    }

    @Test
    void conservaLaFechaDelHechoYElResponsable() {
        Instant hecho = Instant.parse("2026-11-20T10:00:00Z");
        RegistroAuditoria r = new RegistroAuditoria("PreguntaEditada", "AUTORIA", 5L, 2L, "Edito", "{}", hecho);

        assertThat(r.getOcurridoEn()).isEqualTo(hecho);
        assertThat(r.getUsuarioId()).isEqualTo(2L);
        assertThat(r.getPreguntaId()).isEqualTo(5L);
        assertThat(r.esAccionDelSistema()).isFalse();
    }

    @Test
    void recortaTextosDemasiadoLargos() {
        RegistroAuditoria r = new RegistroAuditoria("X", "A", null, null, "d".repeat(5000), "j".repeat(20000), null);

        assertThat(r.getDescripcion()).hasSize(RegistroAuditoria.MAX_DESCRIPCION).endsWith("...");
        assertThat(r.getDatos()).hasSize(RegistroAuditoria.MAX_DATOS);
    }
}
