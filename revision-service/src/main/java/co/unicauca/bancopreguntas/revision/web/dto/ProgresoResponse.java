package co.unicauca.bancopreguntas.revision.web.dto;

import co.unicauca.bancopreguntas.revision.domain.ProgresoRevision;

/** Como va la revision de la pregunta despues de una evaluacion. */
public record ProgresoResponse(int asignados, int evaluados, int pendientes, boolean completa, String dictamenFinal) {

    public static ProgresoResponse from(ProgresoRevision p) {
        return new ProgresoResponse(p.asignados(), p.evaluados(), p.pendientes(), p.completa(), p.dictamenFinal());
    }
}
