package co.unicauca.bancopreguntas.preguntas.dominio;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Clasificacion;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dictamen;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Opciones;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objetos de valor y tipos simples del dominio (DDD). */
class ObjetosDeValorTest {

    @Test
    void lasOpcionesSeComparanPorContenido() {
        Opciones a = new Opciones("1", "2", "3", "4");
        Opciones b = new Opciones("1", "2", "3", "4");

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a.comoLista()).containsExactly("1", "2", "3", "4");
        assertThat(a.getOpcionC()).isEqualTo("3");
    }

    @Test
    void laClasificacionAgrupaCompetenciaTemaSubtemaYDificultad() {
        Clasificacion c = new Clasificacion("Lectura critica", "Argumentacion", "Tesis", Dificultad.BAJA);

        assertThat(c).isEqualTo(new Clasificacion("Lectura critica", "Argumentacion", "Tesis", Dificultad.BAJA));
        assertThat(c.dificultad()).isEqualTo(Dificultad.BAJA);
    }

    @Test
    void elDictamenSeLeeSinImportarMayusculas() {
        assertThat(Dictamen.desde(" aprobada ")).isEqualTo(Dictamen.APROBADA);
        assertThat(Dictamen.desde("RECHAZADA")).isEqualTo(Dictamen.RECHAZADA);
    }

    @Test
    void unDictamenDesconocidoOVacioEsUnaReglaIncumplida() {
        assertThatThrownBy(() -> Dictamen.desde("TAL_VEZ")).isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("desconocido");
        assertThatThrownBy(() -> Dictamen.desde(" ")).isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void losCriteriosPuedenFijarElEstado() {
        CriteriosBusqueda c = new CriteriosBusqueda(2L, null, "t", null, null, "x").conEstado(CodigoEstado.PUBLICADA);

        assertThat(c.estado()).isEqualTo(CodigoEstado.PUBLICADA);
        assertThat(c.autorId()).isEqualTo(2L);
        assertThat(CriteriosBusqueda.tieneTexto(" ")).isFalse();
        assertThat(CriteriosBusqueda.vacios().tema()).isNull();
    }

    @Test
    void laPaginaSeTransformaConservandoLosTotales() {
        Pagina<Integer> p = new Pagina<>(List.of(1, 2), 0, 2, 5, 3);

        Pagina<String> texto = p.map(String::valueOf);

        assertThat(texto.contenido()).containsExactly("1", "2");
        assertThat(texto.totalElementos()).isEqualTo(5);
        assertThat(texto.totalPaginas()).isEqualTo(3);
    }

    @Test
    void cadaEstadoTieneUnNombreLegible() {
        assertThat(CodigoEstado.PENDIENTE_REVISION.getNombre()).isEqualTo("Pendiente de revision");
        assertThat(CodigoEstado.APROBADA.comportamiento().codigo()).isEqualTo(CodigoEstado.APROBADA);
    }
}
