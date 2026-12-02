package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.filtro;

import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.PreguntaEntidad;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** Tema exacto, sin distinguir mayusculas. */
@Component
public class FiltroPorTema implements EstrategiaFiltro {

    @Override
    public boolean aplicaA(CriteriosBusqueda c) {
        return CriteriosBusqueda.tieneTexto(c.tema());
    }

    @Override
    public Specification<PreguntaEntidad> especificacion(CriteriosBusqueda c) {
        String tema = c.tema().strip().toLowerCase(Locale.ROOT);
        return (root, query, cb) -> cb.equal(cb.lower(root.get("tema")), tema);
    }
}
