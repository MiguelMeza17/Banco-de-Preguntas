package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCreada;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FabricaPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FuenteDatosPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

/** Caso de uso HU-1: fabrica (Factory Method + validacion), guarda y anuncia PreguntaCreada. */
public class CrearPreguntaServicio implements CrearPreguntaCasoUso {

    private final RepositorioPreguntas repositorio;
    private final FabricaPreguntas fabrica;
    private final PublicadorEventos eventos;
    private final UnidadDeTrabajo transaccion;

    public CrearPreguntaServicio(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                 PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.fabrica = fabrica;
        this.eventos = eventos;
        this.transaccion = transaccion;
    }

    @Override
    public Pregunta crear(FuenteDatosPregunta datos, Long autorId) {
        if (autorId == null) {
            throw new ReglaNegocioException("La pregunta debe tener un autor.");
        }
        Pregunta nueva = fabrica.crear(datos, autorId);
        return transaccion.ejecutar(() -> {
            Pregunta guardada = repositorio.guardar(nueva);
            eventos.publicar(PreguntaCreada.de(guardada));
            return guardada;
        });
    }
}
