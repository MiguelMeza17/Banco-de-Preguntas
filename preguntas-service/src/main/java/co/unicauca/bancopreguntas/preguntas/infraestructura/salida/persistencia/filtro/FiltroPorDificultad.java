package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.filtro;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.PreguntaEntidad;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public class FiltroPorDificultad implements EstrategiaFiltro {

    @Override
    public boolean aplicaA(CriteriosBusqueda c) {
        return c.dificultad() != null;
    }

    @Override
    public Specification<PreguntaEntidad> especificacion(CriteriosBusqueda c) {
        return (root, query, cb) -> cb.equal(root.get("dificultad"), c.dificultad());
    }
}
