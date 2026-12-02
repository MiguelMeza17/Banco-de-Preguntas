package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.mensajeria;

import java.util.List;

/** Mensaje que publica revision-service al asignar revisores; solo los campos que se usan aqui. */
public record RevisoresAsignadosMensaje(Long preguntaId, List<Long> revisorIds) {
}
