package co.unicauca.bancopreguntas.preguntas.dominio.modelo;

/**
 * Objeto de valor (DDD): ubicacion de la pregunta dentro del banco Saber Pro (RF-05). Agrupa los
 * cuatro datos que siempre viajan juntos y que usan los filtros y, mas adelante, los simulacros.
 */
public record Clasificacion(String competencia, String tema, String subtema, Dificultad dificultad) {
}
