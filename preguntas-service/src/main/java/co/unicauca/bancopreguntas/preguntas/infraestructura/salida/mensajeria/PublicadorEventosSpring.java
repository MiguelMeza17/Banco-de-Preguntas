package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.mensajeria;

import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Publica el evento dentro del proceso; {@link ReenvioEventosAlBus} lo reenvia al bus cuando la
 * transaccion se confirma, para no anunciar cambios que luego se deshacen.
 */
@Component
public class PublicadorEventosSpring implements PublicadorEventos {

    private final ApplicationEventPublisher publisher;

    public PublicadorEventosSpring(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publicar(EventoDominio evento) {
        publisher.publishEvent(evento);
    }
}
