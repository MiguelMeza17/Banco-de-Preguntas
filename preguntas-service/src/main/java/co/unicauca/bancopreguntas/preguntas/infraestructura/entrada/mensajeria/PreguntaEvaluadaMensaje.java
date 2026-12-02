package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.mensajeria;

/**
 * Mensaje que publica revision-service cuando un revisor emite su dictamen; aqui solo se leen los
 * campos que este contexto usa. {@code revisionCompleta} indica si ya evaluaron todos los
 * revisores asignados y {@code resultadoPregunta} el dictamen final en ese caso.
 */
public record PreguntaEvaluadaMensaje(Long preguntaId, boolean revisionCompleta, String resultadoPregunta) {
}
