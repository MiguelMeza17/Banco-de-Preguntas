package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

/**
 * Puerto de entrada HU-6: con base en el historial de revisiones, el autor saca una version
 * mejorada de una pregunta rechazada y, si quiere, la reenvia de una vez a revision.
 */
public interface CrearVersionMejoradaCasoUso {

    /**
     * @param id                pregunta rechazada
     * @param contenidoMejorado contenido corregido; nulo para copiar el actual y editarlo despues
     * @param usuarioId         autor que lo solicita
     * @param enviarARevision   true para dejar la nueva version en Pendiente de revision
     */
    Pregunta crearVersionMejorada(Long id, FuenteDatosPregunta contenidoMejorado, Long usuarioId,
                                  boolean enviarARevision);
}
