package co.unicauca.bancopreguntas.preguntas.dominio.evento;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

import java.time.Instant;

/**
 * HU-6: el autor saco una version mejorada de una pregunta rechazada. Notificaciones avisa a los
 * revisores de la version anterior y al administrador; Auditoria lo deja en la traza.
 */
public record PreguntaVersionada(
        Long preguntaId,
        Long versionAnteriorId,
        Long autorId,
        int version,
        String titulo,
        Instant ocurridoEn
) implements EventoDominio {

    public static PreguntaVersionada de(Pregunta nueva) {
        return new PreguntaVersionada(nueva.getId(), nueva.getVersionAnteriorId(), nueva.getAutorId(),
                nueva.getVersion(), nueva.getTitulo(), nueva.getFechaCreacion());
    }

    @Override
    public String topico() {
        return Topicos.PREGUNTA_VERSIONADA;
    }
}
