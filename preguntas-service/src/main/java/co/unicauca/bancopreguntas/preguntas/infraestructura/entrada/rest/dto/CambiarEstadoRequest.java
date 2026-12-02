package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import io.swagger.v3.oas.annotations.media.Schema;

/** Cuerpo de PATCH /preguntas/{id}/estado. Quien lo solicita se toma del token JWT. */
public record CambiarEstadoRequest(
        @Schema(description = "PENDIENTE_REVISION, BORRADOR, PUBLICADA o ARCHIVADA", example = "PENDIENTE_REVISION")
        CodigoEstado estado
) {
}
