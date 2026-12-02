package co.unicauca.bancopreguntas.auditoria.infraestructura;

/** Topicos del bus que escucha Auditoria (ver docs/corte3/EVENTOS.md). */
public final class Topicos {

    public static final String PREGUNTA_CREADA = "banco.preguntas.creada";
    public static final String PREGUNTA_EDITADA = "banco.preguntas.editada";
    public static final String PREGUNTA_ENVIADA_A_REVISION = "banco.preguntas.enviada-revision";
    public static final String PREGUNTA_CAMBIO_ESTADO = "banco.preguntas.cambio-estado";
    public static final String PREGUNTA_VERSIONADA = "banco.preguntas.versionada";
    public static final String REVISORES_ASIGNADOS = "banco.revisiones.revisores-asignados";
    public static final String PREGUNTA_EVALUADA = "banco.revisiones.pregunta-evaluada";

    private Topicos() {
    }
}
