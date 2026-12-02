package co.unicauca.bancopreguntas.notificaciones.evento;

import java.util.List;
import java.util.Set;

/**
 * Version local de los eventos que consume este servicio: solo los campos que necesita.
 * Los productores pueden agregar campos sin romper a este consumidor.
 */
public final class Eventos {

    private Eventos() {
    }

    public record PreguntaCreada(Long preguntaId, Long autorId, String titulo) {
    }

    /** {@code version} es nula en mensajes del corte 2 (equivale a la version 1). */
    public record PreguntaEnviadaARevision(Long preguntaId, Long autorId, String titulo, Integer version) {

        public PreguntaEnviadaARevision(Long preguntaId, Long autorId, String titulo) {
            this(preguntaId, autorId, titulo, null);
        }

        public boolean esVersionMejorada() {
            return version != null && version > 1;
        }
    }

    public record RevisoresAsignados(Long preguntaId, List<Long> revisionIds, List<Long> revisorIds) {
    }

    public record PreguntaEvaluada(Long revisionId, Long preguntaId, Long revisorId, String resultado,
                                   String observaciones, Set<String> destinatarios, boolean revisionCompleta,
                                   String resultadoPregunta) {
    }

    /** HU-6: el autor saco una version mejorada de una pregunta rechazada. */
    public record PreguntaVersionada(Long preguntaId, Long versionAnteriorId, Long autorId, int version,
                                     String titulo) {
    }

    /** Topicos del bus (ver docs/corte3/EVENTOS.md). */
    public static final String PREGUNTA_CREADA = "banco.preguntas.creada";
    public static final String PREGUNTA_ENVIADA_A_REVISION = "banco.preguntas.enviada-revision";
    public static final String PREGUNTA_VERSIONADA = "banco.preguntas.versionada";
    public static final String REVISORES_ASIGNADOS = "banco.revisiones.revisores-asignados";
    public static final String PREGUNTA_EVALUADA = "banco.revisiones.pregunta-evaluada";
}
