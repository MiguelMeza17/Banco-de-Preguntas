package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

/**
 * Puerto de entrada que usa el adaptador de mensajeria: el contexto de Revision avisa que empezo
 * la revision o que hay dictamen final. Las dos operaciones son idempotentes.
 */
public interface RegistrarResultadoRevisionCasoUso {

    void registrarInicioRevision(Long preguntaId);

    void registrarDictamen(Long preguntaId, String resultado);
}
