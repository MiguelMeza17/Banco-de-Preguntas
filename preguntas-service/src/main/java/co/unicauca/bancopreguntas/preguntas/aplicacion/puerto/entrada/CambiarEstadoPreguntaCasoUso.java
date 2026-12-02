package co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;

/** Puerto de entrada HU-2: cambiar el estado de una pregunta por solicitud de un usuario. */
public interface CambiarEstadoPreguntaCasoUso {

    Pregunta cambiarEstado(Long id, CodigoEstado destino, Long usuarioId);
}
