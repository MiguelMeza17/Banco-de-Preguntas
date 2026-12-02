package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

/** Puerto de entrada RF-06: el autor modifica su pregunta mientras esta en Borrador. */
public interface EditarPreguntaCasoUso {

    Pregunta editar(Long id, FuenteDatosPregunta datos, Long usuarioId);
}
