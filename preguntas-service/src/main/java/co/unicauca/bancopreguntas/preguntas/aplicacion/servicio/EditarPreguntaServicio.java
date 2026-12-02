package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.EditarPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaEditada;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FabricaPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

/** Caso de uso RF-06: el autor edita su pregunta en Borrador; queda en la traza (RF-29). */
public class EditarPreguntaServicio implements EditarPreguntaCasoUso {

    private final RepositorioPreguntas repositorio;
    private final FabricaPreguntas fabrica;
    private final PublicadorEventos eventos;
    private final UnidadDeTrabajo transaccion;

    public EditarPreguntaServicio(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                  PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.fabrica = fabrica;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    @Override
    public Pregunta editar(Long id, FuenteDatosPregunta datos, Long usuarioId) {
        return transaccion.ejecutar(() -> {
            Pregunta pregunta = repositorio.buscarPorId(id).orElseThrow(() -> new PreguntaNoEncontradaException(id));
            Pregunta cambios = fabrica.crear(datos, pregunta.getAutorId());
            pregunta.actualizarContenido(cambios, usuarioId);
            Pregunta guardada = repositorio.guardar(pregunta);
            eventos.publicar(PreguntaEditada.de(guardada, usuarioId));
            return guardada;
        });
    }
}
