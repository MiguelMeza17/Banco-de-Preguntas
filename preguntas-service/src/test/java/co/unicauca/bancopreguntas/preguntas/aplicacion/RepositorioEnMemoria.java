package co.unicauca.bancopreguntas.preguntas.aplicacion;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Adaptador de prueba del puerto de salida: guarda en un mapa. Demuestra la ventaja del hexagono:
 * los casos de uso se prueban sin base de datos ni Spring.
 */
class RepositorioEnMemoria implements RepositorioPreguntas {

    final Map<Long, Pregunta> datos = new LinkedHashMap<>();
    private long secuencia = 0;
    int guardados = 0;

    @Override
    public Pregunta guardar(Pregunta p) {
        guardados++;
        Long id = p.getId() == null ? ++secuencia : p.getId();
        Pregunta copia = new Pregunta.Builder()
                .id(id).tipo(p.getTipo()).titulo(p.getTitulo()).contexto(p.getContexto())
                .enunciado(p.getEnunciado()).opciones(p.getOpciones()).respuestaCorrecta(p.getRespuestaCorrecta())
                .justificacion(p.getJustificacion()).bibliografia(p.getBibliografia())
                .competencia(p.getCompetencia()).tema(p.getTema()).subtema(p.getSubtema())
                .dificultad(p.getDificultad()).autorId(p.getAutorId()).estado(p.getEstado())
                .version(p.getVersion(), p.getVersionAnteriorId())
                .fechas(p.getFechaCreacion(), p.getFechaActualizacion())
                .reconstituir();
        datos.put(id, copia);
        return copia;
    }

    @Override
    public Optional<Pregunta> buscarPorId(Long id) {
        return Optional.ofNullable(datos.get(id));
    }

    @Override
    public Pagina<Pregunta> buscar(CriteriosBusqueda c, int pagina, int tamano) {
        List<Pregunta> filtradas = new ArrayList<>(datos.values().stream()
                .filter(p -> c.autorId() == null || c.autorId().equals(p.getAutorId()))
                .filter(p -> c.estado() == null || c.estado() == p.getEstado())
                .toList());
        int desde = Math.min(pagina * tamano, filtradas.size());
        int hasta = Math.min(desde + tamano, filtradas.size());
        int totalPaginas = (int) Math.ceil(filtradas.size() / (double) tamano);
        return new Pagina<>(filtradas.subList(desde, hasta), pagina, tamano, filtradas.size(), totalPaginas);
    }

    @Override
    public Optional<Pregunta> buscarVersionSiguiente(Long versionAnteriorId) {
        return datos.values().stream().filter(p -> versionAnteriorId.equals(p.getVersionAnteriorId())).findFirst();
    }
}
