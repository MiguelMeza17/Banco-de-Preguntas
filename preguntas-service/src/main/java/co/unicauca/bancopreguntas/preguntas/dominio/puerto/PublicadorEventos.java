package co.unicauca.bancopreguntas.preguntas.dominio.puerto;

import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;

/**
 * Puerto de salida (arquitectura hexagonal) para anunciar eventos de dominio. El nucleo no conoce
 * la tecnologia del bus: el adaptador JMS lo implementa en infraestructura (patron Observer).
 */
public interface PublicadorEventos {

    void publicar(EventoDominio evento);
}
