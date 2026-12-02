package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.RegistrarResultadoRevisionCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dictamen;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

/**
 * Reacciones a los eventos del contexto de Revision. Son idempotentes porque el bus puede entregar
 * un mensaje mas de una vez: si la pregunta ya no esta en el estado esperado no se hace nada.
 */
public class RegistrarResultadoRevisionServicio implements RegistrarResultadoRevisionCasoUso {

    private final RepositorioPreguntas repositorio;
    private final PublicadorEventos eventos;
    private final UnidadDeTrabajo transaccion;

    public RegistrarResultadoRevisionServicio(RepositorioPreguntas repositorio, PublicadorEventos eventos,
                                              UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    @Override
    public void registrarInicioRevision(Long preguntaId) {
        transaccion.ejecutar(() -> {
            Pregunta pregunta = existente(preguntaId);
            if (pregunta.getEstado() == CodigoEstado.PENDIENTE_REVISION) {
                pregunta.iniciarRevision();
                guardarYPublicar(pregunta);
            }
        });
    }

    @Override
    public void registrarDictamen(Long preguntaId, String resultado) {
        Dictamen dictamen = Dictamen.desde(resultado);
        transaccion.ejecutar(() -> {
            Pregunta pregunta = existente(preguntaId);
            if (pregunta.getEstado() != CodigoEstado.EN_REVISION) {
                return;
            }
            pregunta.registrarDictamen(dictamen);
            guardarYPublicar(pregunta);
        });
    }

    private void guardarYPublicar(Pregunta pregunta) {
        var cambios = pregunta.extraerEventos();
        repositorio.guardar(pregunta);
        cambios.forEach(eventos::publicar);
    }

    private Pregunta existente(Long id) {
        return repositorio.buscarPorId(id).orElseThrow(() -> new PreguntaNoEncontradaException(id));
    }
}
