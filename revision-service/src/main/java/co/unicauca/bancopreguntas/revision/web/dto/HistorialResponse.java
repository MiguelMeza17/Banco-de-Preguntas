package co.unicauca.bancopreguntas.revision.web.dto;

import java.util.List;

/** Historial de revisiones de una pregunta con sus observaciones (HU-6, RF-19). */
public record HistorialResponse(Long preguntaId, ProgresoResponse progreso, List<RevisionResponse> revisiones) {
}
