package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.filtro.CombinadorFiltros;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Adaptador de salida (arquitectura hexagonal) que implementa el puerto {@link RepositorioPreguntas}
 * con JPA. Los filtros se traducen a SQL con el patron Strategy ({@link CombinadorFiltros}) para que
 * el filtrado y la paginacion se resuelvan en la base de datos.
 */
@Repository
public class RepositorioPreguntasJpa implements RepositorioPreguntas {

    private final PreguntaJpaRepository jpa;
    private final CombinadorFiltros filtros;

    public RepositorioPreguntasJpa(PreguntaJpaRepository jpa, CombinadorFiltros filtros) {
        this.jpa = jpa;
        this.filtros = filtros;
    }

    @Override
    public Pregunta guardar(Pregunta pregunta) {
        return MapeadorPregunta.aDominio(jpa.save(MapeadorPregunta.aEntidad(pregunta)));
    }

    @Override
    public Optional<Pregunta> buscarPorId(Long id) {
        return jpa.findById(id).map(MapeadorPregunta::aDominio);
    }

    @Override
    public Pagina<Pregunta> buscar(CriteriosBusqueda criterios, int pagina, int tamano) {
        PageRequest solicitud = PageRequest.of(pagina, tamano,
                Sort.by(Sort.Direction.DESC, "fechaActualizacion").and(Sort.by("id")));
        Page<PreguntaEntidad> resultado = jpa.findAll(filtros.combinar(criterios), solicitud);
        return new Pagina<>(resultado.getContent().stream().map(MapeadorPregunta::aDominio).toList(),
                resultado.getNumber(), resultado.getSize(), resultado.getTotalElements(), resultado.getTotalPages());
    }

    @Override
    public Optional<Pregunta> buscarVersionSiguiente(Long versionAnteriorId) {
        return jpa.findFirstByVersionAnteriorId(versionAnteriorId).map(MapeadorPregunta::aDominio);
    }
}
