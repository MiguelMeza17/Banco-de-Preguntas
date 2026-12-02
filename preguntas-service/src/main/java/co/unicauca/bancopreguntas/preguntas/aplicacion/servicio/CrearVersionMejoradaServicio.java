package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearVersionMejoradaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaEnviadaARevision;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaVersionada;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FabricaPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

import java.util.ArrayList;
import java.util.List;

/**
 * Caso de uso HU-6. Pasos:
 * <ol>
 *     <li>Si viene contenido nuevo, se fabrica y valida igual que al crear (Factory Method).</li>
 *     <li>El agregado clona la pregunta rechazada como nueva version (Prototype) y archiva la anterior.</li>
 *     <li>Si el autor lo pide, la nueva version se envia de una vez a revision.</li>
 *     <li>Se publican PreguntaVersionada y los cambios de estado para notificar y auditar.</li>
 * </ol>
 */
public class CrearVersionMejoradaServicio implements CrearVersionMejoradaCasoUso {

    private final RepositorioPreguntas repositorio;
    private final FabricaPreguntas fabrica;
    private final PublicadorEventos eventos;
    private final UnidadDeTrabajo transaccion;

    public CrearVersionMejoradaServicio(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                        PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.fabrica = fabrica;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    @Override
    public Pregunta crearVersionMejorada(Long id, FuenteDatosPregunta contenidoMejorado, Long usuarioId,
                                         boolean enviarARevision) {
        return transaccion.ejecutar(() -> {
            Pregunta anterior = repositorio.buscarPorId(id).orElseThrow(() -> new PreguntaNoEncontradaException(id));
            Pregunta contenido = contenidoMejorado == null ? null : fabrica.crear(contenidoMejorado, anterior.getAutorId());

            Pregunta nueva = anterior.crearVersionMejorada(usuarioId, contenido);
            List<EventoDominio> cambios = new ArrayList<>(anterior.extraerEventos());
            repositorio.guardar(anterior);

            Pregunta guardada = repositorio.guardar(nueva);
            cambios.add(PreguntaVersionada.de(guardada));
            if (enviarARevision) {
                guardada.enviarARevision(usuarioId);
                cambios.addAll(guardada.extraerEventos());
                guardada = repositorio.guardar(guardada);
                cambios.add(PreguntaEnviadaARevision.de(guardada));
            }
            cambios.forEach(eventos::publicar);
            return guardada;
        });
    }
}
