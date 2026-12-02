package co.unicauca.bancopreguntas.preguntas.dominio.evento;

import java.time.Instant;

/**
 * La pregunta paso de un estado a otro (RF-14, RF-15). Lo registra el propio agregado en cada
 * transicion; {@code usuarioId} es nulo cuando el cambio lo provoca otro contexto (por ejemplo el
 * dictamen de la revision por pares).
 */
public record PreguntaCambioDeEstado(
        Long preguntaId,
        Long usuarioId,
        String estadoAnterior,
        String estadoNuevo,
        Instant ocurridoEn
) implements EventoDominio {

    @Override
    public String topico() {
        return Topicos.PREGUNTA_CAMBIO_ESTADO;
    }
}
