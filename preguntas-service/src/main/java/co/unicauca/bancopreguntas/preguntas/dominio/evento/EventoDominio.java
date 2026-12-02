package co.unicauca.bancopreguntas.preguntas.dominio.evento;

/**
 * Evento de dominio del contexto de Autoria: algo que ya ocurrio y que interesa a otros contextos
 * (notificaciones, auditoria). Un adaptador de salida lo reenvia al bus de eventos.
 */
public interface EventoDominio {

    /** Topico logico del bus donde se publica (ver {@link Topicos}). */
    String topico();
}
