package co.unicauca.bancopreguntas.notificaciones.service;

import co.unicauca.bancopreguntas.notificaciones.domain.Notificacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Patron Decorator (GoF, estructural): envuelve cualquier {@link CanalNotificacion} y le agrega
 * reintentos sin modificarlo. Si el canal real (correo, SMS...) falla de forma transitoria, el
 * aviso se intenta de nuevo; si sigue fallando se registra y la notificacion queda en la bandeja
 * del usuario, que es la fuente de verdad. Se pueden apilar mas decoradores (registro, metricas).
 */
public class CanalConReintentos implements CanalNotificacion {

    private static final Logger log = LoggerFactory.getLogger(CanalConReintentos.class);

    private final CanalNotificacion envuelto;
    private final int intentos;

    public CanalConReintentos(CanalNotificacion envuelto, int intentos) {
        if (intentos < 1) {
            throw new IllegalArgumentException("Debe haber al menos un intento.");
        }
        this.envuelto = envuelto;
        this.intentos = intentos;
    }

    @Override
    public void enviar(Notificacion notificacion) {
        for (int intento = 1; intento <= intentos; intento++) {
            try {
                envuelto.enviar(notificacion);
                return;
            } catch (RuntimeException e) {
                log.warn("Fallo el envio de la notificacion {} (intento {} de {}): {}",
                        notificacion.getId(), intento, intentos, e.getMessage());
            }
        }
        log.error("No se pudo entregar la notificacion {} por el canal externo; queda solo en la bandeja.",
                notificacion.getId());
    }
}
