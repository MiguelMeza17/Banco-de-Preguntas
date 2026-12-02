package co.unicauca.bancopreguntas.preguntas.dominio.modelo;

public class PreguntaNoEncontradaException extends RuntimeException {

    public PreguntaNoEncontradaException(Long id) {
        super("No existe la pregunta " + id + ".");
    }
}
