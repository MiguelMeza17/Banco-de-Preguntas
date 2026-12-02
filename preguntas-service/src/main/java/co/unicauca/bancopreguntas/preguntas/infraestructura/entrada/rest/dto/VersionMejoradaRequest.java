package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Cuerpo de POST /preguntas/{id}/versiones (HU-6). */
public record VersionMejoradaRequest(
        @Schema(description = "Contenido corregido segun las observaciones; si se omite se copia el actual "
                + "y la nueva version queda en Borrador para editarla")
        PreguntaRequest contenido,
        @Schema(description = "true para reenviar la nueva version a revision de una vez", example = "true")
        boolean enviarARevision
) {
}
