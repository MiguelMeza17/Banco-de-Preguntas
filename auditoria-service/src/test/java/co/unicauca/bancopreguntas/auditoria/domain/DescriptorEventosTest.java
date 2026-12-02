package co.unicauca.bancopreguntas.auditoria.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/** Cada evento del bus se traduce a una entrada legible de la traza. */
class DescriptorEventosTest {

    private final ObjectMapper json = new ObjectMapper();
    private final DescriptorEventos descriptor = new DescriptorEventos();

    private RegistroAuditoria describir(String tipo, String cuerpo) throws Exception {
        return descriptor.describir(tipo, json.readTree(cuerpo));
    }

    @Test
    void cambioDeEstadoConResponsableYFecha() throws Exception {
        RegistroAuditoria r = describir("PreguntaCambioDeEstado",
                "{\"preguntaId\":7,\"usuarioId\":2,\"estadoAnterior\":\"BORRADOR\",\"estadoNuevo\":\"PENDIENTE_REVISION\","
                        + "\"ocurridoEn\":\"2026-11-20T10:00:00Z\"}");

        assertThat(r.getPreguntaId()).isEqualTo(7L);
        assertThat(r.getUsuarioId()).isEqualTo(2L);
        assertThat(r.getContextoOrigen()).isEqualTo("AUTORIA");
        assertThat(r.getDescripcion()).contains("BORRADOR").contains("PENDIENTE_REVISION");
        assertThat(r.getOcurridoEn()).isEqualTo(Instant.parse("2026-11-20T10:00:00Z"));
    }

    @Test
    void unCambioDelSistemaNoTieneUsuario() throws Exception {
        RegistroAuditoria r = describir("PreguntaCambioDeEstado",
                "{\"preguntaId\":7,\"usuarioId\":null,\"estadoAnterior\":\"EN_REVISION\",\"estadoNuevo\":\"APROBADA\"}");

        assertThat(r.esAccionDelSistema()).isTrue();
    }

    @Test
    void laCreacionUsaAlAutorComoResponsable() throws Exception {
        RegistroAuditoria r = describir("PreguntaCreada", "{\"preguntaId\":1,\"autorId\":2,\"titulo\":\"Graficas\"}");

        assertThat(r.getUsuarioId()).isEqualTo(2L);
        assertThat(r.getDescripcion()).contains("Graficas");
    }

    @Test
    void laEvaluacionIndicaSiLaRevisionQuedoCompleta() throws Exception {
        RegistroAuditoria completa = describir("PreguntaEvaluada",
                "{\"preguntaId\":1,\"revisorId\":3,\"resultado\":\"APROBADA\",\"revisionCompleta\":true,"
                        + "\"resultadoPregunta\":\"APROBADA\"}");
        RegistroAuditoria parcial = describir("PreguntaEvaluada",
                "{\"preguntaId\":1,\"revisorId\":4,\"resultado\":\"APROBADA\",\"revisionCompleta\":false}");

        assertThat(completa.getContextoOrigen()).isEqualTo("REVISION");
        assertThat(completa.getUsuarioId()).isEqualTo(3L);
        assertThat(completa.getDescripcion()).contains("Revision completa");
        assertThat(parcial.getDescripcion()).contains("Faltan revisores");
    }

    @Test
    void laVersionadaYLaAsignacionSeDescriben() throws Exception {
        assertThat(describir("PreguntaVersionada", "{\"preguntaId\":2,\"versionAnteriorId\":1,\"autorId\":2,\"version\":2}")
                .getDescripcion()).contains("version 2").contains("pregunta 1");
        assertThat(describir("RevisoresAsignados", "{\"preguntaId\":2,\"revisorIds\":[3,4]}")
                .getDescripcion()).contains("[3,4]");
        assertThat(describir("PreguntaEditada", "{\"preguntaId\":2,\"usuarioId\":2,\"titulo\":\"T\"}")
                .getUsuarioId()).isEqualTo(2L);
        assertThat(describir("PreguntaEnviadaARevision", "{\"preguntaId\":2,\"autorId\":2,\"titulo\":\"T\"}")
                .getDescripcion()).contains("envio a revision");
    }

    @Test
    void unEventoDesconocidoIgualSeRegistra() throws Exception {
        RegistroAuditoria r = describir("SimulacroGenerado", "{\"preguntaId\":9}");

        assertThat(descriptor.conoce("SimulacroGenerado")).isFalse();
        assertThat(r.getTipoEvento()).isEqualTo("SimulacroGenerado");
        assertThat(r.getContextoOrigen()).isEqualTo("DESCONOCIDO");
        assertThat(r.getDatos()).contains("\"preguntaId\":9");
    }

    @Test
    void aceptaFechasEnSegundosDesdeEpoch() throws Exception {
        RegistroAuditoria r = describir("PreguntaCreada", "{\"preguntaId\":1,\"autorId\":2,\"titulo\":\"x\",\"ocurridoEn\":1795000000.5}");

        assertThat(r.getOcurridoEn().getEpochSecond()).isEqualTo(1795000000L);
    }
}
