package co.unicauca.bancopreguntas.preguntas.aplicacion;

import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;

import java.util.ArrayList;
import java.util.List;

/** Registra los eventos publicados para verificarlos en las pruebas. */
class PublicadorEnMemoria implements PublicadorEventos {

    final List<EventoDominio> publicados = new ArrayList<>();

    @Override
    public void publicar(EventoDominio evento) {
        publicados.add(evento);
    }

    <T> List<T> deTipo(Class<T> tipo) {
        return publicados.stream().filter(tipo::isInstance).map(tipo::cast).toList();
    }
}
