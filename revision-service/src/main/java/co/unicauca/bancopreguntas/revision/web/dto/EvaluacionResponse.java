package co.unicauca.bancopreguntas.revision.web.dto;

/**
 * Respuesta de POST /revisiones/{id}/evaluar. Ademas de la revision evaluada trae el progreso de la
 * pregunta, para que el cliente muestre de inmediato si quedo Aprobada/Rechazada o cuantos
 * revisores faltan, sin esperar a que el evento llegue a preguntas-service (correccion del corte 2).
 */
public record EvaluacionResponse(RevisionResponse revision, ProgresoResponse progreso) {
}
