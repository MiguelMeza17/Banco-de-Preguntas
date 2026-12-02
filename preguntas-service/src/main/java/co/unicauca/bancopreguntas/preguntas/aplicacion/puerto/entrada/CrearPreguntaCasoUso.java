package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

/** Puerto de entrada HU-1: un autor crea una pregunta que nace en Borrador. */
public interface CrearPreguntaCasoUso {

    Pregunta crear(FuenteDatosPregunta datos, Long autorId);
}
