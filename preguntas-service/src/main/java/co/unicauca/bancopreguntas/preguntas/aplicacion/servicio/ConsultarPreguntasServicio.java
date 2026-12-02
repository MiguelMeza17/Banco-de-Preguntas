package co.unicauca.bancopreguntas.preguntas.aplicacion.servicio;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.ConsultarPreguntasCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Casos de uso de consulta: una pregunta, listado paginado (HU-3) y cadena de versiones (HU-6). */
public class ConsultarPreguntasServicio implements ConsultarPreguntasCasoUso {

    private final RepositorioPreguntas repositorio;
    private final UnidadDeTrabajo transaccion;

    public ConsultarPreguntasServicio(RepositorioPreguntas repositorio, UnidadDeTrabajo transaccion) {
        this.repositorio = repositorio;
        this.transaccion = transaccion;
    }

    @Override
    public Pregunta buscar(Long id) {
        return transaccion.consultar(() -> existente(id));
    }

    @Override
    public Pagina<Pregunta> buscar(CriteriosBusqueda criterios, int pagina, int tamano) {
        int tamanoValido = Math.min(Math.max(tamano, 1), TAMANO_MAXIMO_PAGINA);
        CriteriosBusqueda c = criterios == null ? CriteriosBusqueda.vacios() : criterios;
        return transaccion.consultar(() -> repositorio.buscar(c, Math.max(pagina, 0), tamanoValido));
    }

    @Override
    public List<Pregunta> versiones(Long id) {
        return transaccion.consultar(() -> {
            Pregunta actual = existente(id);
            List<Pregunta> anteriores = new ArrayList<>();
            Set<Long> vistas = new HashSet<>();
            vistas.add(actual.getId());
            Pregunta cursor = actual;
            while (cursor.getVersionAnteriorId() != null && vistas.add(cursor.getVersionAnteriorId())) {
                Optional<Pregunta> previa = repositorio.buscarPorId(cursor.getVersionAnteriorId());
                if (previa.isEmpty()) {
                    break;
                }
                cursor = previa.get();
                anteriores.add(cursor);
            }
            Collections.reverse(anteriores);
            List<Pregunta> cadena = new ArrayList<>(anteriores);
            cadena.add(actual);
            cursor = actual;
            Optional<Pregunta> siguiente;
            while ((siguiente = repositorio.buscarVersionSiguiente(cursor.getId())).isPresent()
                    && vistas.add(siguiente.get().getId())) {
                cursor = siguiente.get();
                cadena.add(cursor);
            }
            return List.copyOf(cadena);
        });
    }

    private Pregunta existente(Long id) {
        return repositorio.buscarPorId(id).orElseThrow(() -> new PreguntaNoEncontradaException(id));
    }
}
