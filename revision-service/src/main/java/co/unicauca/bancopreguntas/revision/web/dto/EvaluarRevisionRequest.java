package co.unicauca.bancopreguntas.revision.web.dto;

import co.unicauca.bancopreguntas.revision.domain.EstadoRevision;

/**
 * Cuerpo de {@code POST /revisiones/{id}/evaluar}. El revisor se toma del token JWT.
 *
 * @param resultado     APROBADA o RECHAZADA
 * @param observaciones comentarios para el autor (obligatorios al rechazar)
 */
public record EvaluarRevisionRequest(
        EstadoRevision resultado,
        String observaciones
) {
}
