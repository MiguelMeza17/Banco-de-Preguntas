package co.unicauca.bancopreguntas.preguntas.dominio.evento;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.time.Instant;

/** El autor modifico el contenido de una pregunta en Borrador (trazabilidad RF-29 y RF-30). */
public record PreguntaEditada(
        Long preguntaId,
        Long usuarioId,
        String titulo,
        Instant ocurridoEn
) implements EventoDominio {

    public static PreguntaEditada de(Pregunta p, Long usuarioId) {
        return new PreguntaEditada(p.getId(), usuarioId, p.getTitulo(), p.getFechaActualizacion());
    }

    @Override
    public String topico() {
        return Topicos.PREGUNTA_EDITADA;
    }
}
