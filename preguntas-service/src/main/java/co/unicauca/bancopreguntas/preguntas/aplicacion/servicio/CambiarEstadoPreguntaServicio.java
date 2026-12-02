package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CambiarEstadoPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaEnviadaARevision;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

/**
 * Caso de uso HU-2: cambia el estado por solicitud de un usuario (PATCH /preguntas/{id}/estado).
 * Las transiciones En revision, Aprobada y Rechazada las decide el contexto de Revision por medio
 * de eventos, por eso no se aceptan aqui.
 */
public class CambiarEstadoPreguntaServicio implements CambiarEstadoPreguntaCasoUso {

    private final RepositorioPreguntas repositorio;
    private final PublicadorEventos eventos;
    private final UnidadDeTrabajo transaccion;

    public CambiarEstadoPreguntaServicio(RepositorioPreguntas repositorio, PublicadorEventos eventos,
                                         UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    @Override
    public Pregunta cambiarEstado(Long id, CodigoEstado destino, Long usuarioId) {
        if (destino == null) {
            throw new ReglaNegocioException("Debe indicar el estado destino.");
        }
        return transaccion.ejecutar(() -> {
            Pregunta pregunta = repositorio.buscarPorId(id).orElseThrow(() -> new PreguntaNoEncontradaException(id));
            switch (destino) {
                case PENDIENTE_REVISION -> pregunta.enviarARevision(usuarioId);
                case BORRADOR -> pregunta.devolverABorrador(usuarioId);
                case PUBLICADA -> pregunta.publicar(usuarioId);
                case ARCHIVADA -> pregunta.archivar(usuarioId);
                case EN_REVISION, APROBADA, RECHAZADA -> throw new ReglaNegocioException(
                        "El estado " + destino.getNombre() + " lo asigna el proceso de revision por pares.");
            }
            var cambios = pregunta.extraerEventos();
            Pregunta guardada = repositorio.guardar(pregunta);
            cambios.forEach(eventos::publicar);
            if (destino == CodigoEstado.PENDIENTE_REVISION) {
                eventos.publicar(PreguntaEnviadaARevision.de(guardada));
            }
            return guardada;
        });
    }
}
