package co.unicauca.bancopreguntas.auditoria.infraestructura;

import co.unicauca.bancopreguntas.auditoria.service.AuditoriaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

/**
 * Observador de todos los topicos del bus. Lee el mensaje crudo (JSON + cabecera {@code _tipo}) en
 * vez de convertirlo a clases, asi Auditoria no depende de la forma exacta de los eventos de los
 * otros contextos y tambien registra eventos que aun no conoce.
 */
@Component
public class ConsumidorEventos {

    private static final Logger log = LoggerFactory.getLogger(ConsumidorEventos.class);

    private final AuditoriaService service;
    private final ObjectMapper json;

    public ConsumidorEventos(AuditoriaService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @JmsListener(destination = Topicos.PREGUNTA_CREADA, subscription = "auditoria.pregunta-creada",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void preguntaCreada(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.PREGUNTA_EDITADA, subscription = "auditoria.pregunta-editada",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void preguntaEditada(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.PREGUNTA_ENVIADA_A_REVISION, subscription = "auditoria.enviada-revision",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void preguntaEnviada(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.PREGUNTA_CAMBIO_ESTADO, subscription = "auditoria.cambio-estado",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void cambioDeEstado(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.PREGUNTA_VERSIONADA, subscription = "auditoria.pregunta-versionada",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void preguntaVersionada(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.REVISORES_ASIGNADOS, subscription = "auditoria.revisores-asignados",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void revisoresAsignados(Message m) {
        registrar(m);
    }

    @JmsListener(destination = Topicos.PREGUNTA_EVALUADA, subscription = "auditoria.pregunta-evaluada",
            containerFactory = MensajeriaConfig.FABRICA_SUSCRIPCIONES)
    public void preguntaEvaluada(Message m) {
        registrar(m);
    }

    void registrar(Message mensaje) {
        try {
            String tipo = mensaje.getStringProperty("_tipo");
            String cuerpo = mensaje instanceof TextMessage t ? t.getText() : null;
            if (tipo == null || cuerpo == null) {
                log.warn("Mensaje sin tipo o sin cuerpo JSON; se ignora.");
                return;
            }
            JsonNode evento = json.readTree(cuerpo);
            service.registrar(tipo, evento);
            log.info("Auditado {} de la pregunta {}", tipo, evento.path("preguntaId"));
        } catch (JMSException | com.fasterxml.jackson.core.JsonProcessingException e) {
            log.warn("No se pudo leer el mensaje para auditarlo: {}", e.getMessage());
        }
    }
}
