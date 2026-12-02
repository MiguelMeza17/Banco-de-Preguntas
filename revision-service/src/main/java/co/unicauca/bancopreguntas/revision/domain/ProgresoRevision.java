package co.unicauca.bancopreguntas.revision.domain;

import java.util.List;

/**
 * Objeto de valor: como va la revision por pares de una pregunta. Lo calcula el dominio a partir de
 * las revisiones asignadas para que el cliente sepa cuantos revisores faltan y, si ya evaluaron
 * todos, cual es el dictamen final (basta un rechazo para que la pregunta quede rechazada).
 *
 * @param asignados     revisores asignados a la pregunta
 * @param evaluados     revisores que ya emitieron dictamen
 * @param dictamenFinal APROBADA o RECHAZADA cuando la revision esta completa; nulo si faltan revisores
 */
public record ProgresoRevision(int asignados, int evaluados, String dictamenFinal) {

    public static ProgresoRevision de(List<Revision> revisiones) {
        int evaluados = (int) revisiones.stream().filter(Revision::tieneDictamen).count();
        boolean completa = !revisiones.isEmpty() && evaluados == revisiones.size();
        String dictamen = null;
        if (completa) {
            boolean algunRechazo = revisiones.stream().anyMatch(r -> r.getEstado() == EstadoRevision.RECHAZADA);
            dictamen = (algunRechazo ? EstadoRevision.RECHAZADA : EstadoRevision.APROBADA).name();
        }
        return new ProgresoRevision(revisiones.size(), evaluados, dictamen);
    }

    public boolean completa() {
        return dictamenFinal != null;
    }

    public int pendientes() {
        return asignados - evaluados;
    }
}
