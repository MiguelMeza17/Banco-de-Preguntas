package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.mensajeria;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.RegistrarResultadoRevisionCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.Topicos;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.infraestructura.salida.mensajeria.MensajeriaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Adaptador de entrada por mensajeria (patron Observer): escucha los eventos del contexto de
 * Revision y llama al puerto de entrada para mantener el estado de la pregunta sincronizado, sin
 * llamadas directas entre servicios.
 */
@Component
public class ConsumidorEventosRevision {

    private static final Logger log = LoggerFactory.getLogger(ConsumidorEventosRevision.class);

    private final RegistrarResultadoRevisionCasoUso casoUso;

    public ConsumidorEventosRevision(RegistrarResultadoRevisionCasoUso casoUso) {
        this.casoUso = casoUso;
    }

    @JmsListener(destination = Topicos.REVISORES_ASIGNADOS,
            subscription = "preguntas-service.revisores-asignados",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void alAsignarRevisores(RevisoresAsignadosMensaje evento) {
        log.info("Recibido RevisoresAsignados: {}", evento);
        ejecutar(() -> casoUso.registrarInicioRevision(evento.preguntaId()));
    }

    @JmsListener(destination = Topicos.PREGUNTA_EVALUADA,
            subscription = "preguntas-service.pregunta-evaluada",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void alEvaluarPregunta(PreguntaEvaluadaMensaje evento) {
        log.info("Recibido PreguntaEvaluada: {}", evento);
        if (evento.revisionCompleta()) {
            ejecutar(() -> casoUso.registrarDictamen(evento.preguntaId(), evento.resultadoPregunta()));
        }
    }

    /** Los errores de negocio no se reintentan: el mensaje no se volveria valido. */
    private void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (PreguntaNoEncontradaException | ReglaNegocioException e) {
            log.warn("Evento ignorado: {}", e.getMessage());
        }
    }
}
