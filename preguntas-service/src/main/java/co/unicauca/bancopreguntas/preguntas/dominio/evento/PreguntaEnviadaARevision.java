package co.unicauca.bancopreguntas.preguntas.dominio.evento;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.time.Instant;

/** El autor envio la pregunta a revision: el administrador debe asignar revisores. */
public record PreguntaEnviadaARevision(
        Long preguntaId,
        Long autorId,
        String titulo,
        int version,
        Long versionAnteriorId,
        Instant ocurridoEn
) implements EventoDominio {

    public static PreguntaEnviadaARevision de(Pregunta p) {
        return new PreguntaEnviadaARevision(p.getId(), p.getAutorId(), p.getTitulo(), p.getVersion(),
                p.getVersionAnteriorId(), p.getFechaActualizacion());
    }

    @Override
    public String topico() {
        return Topicos.PREGUNTA_ENVIADA_A_REVISION;
    }
}
