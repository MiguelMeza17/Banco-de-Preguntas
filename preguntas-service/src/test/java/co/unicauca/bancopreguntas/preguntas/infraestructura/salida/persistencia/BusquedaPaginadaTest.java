package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia.filtro.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Estrategias de filtrado contra una base H2 real: los filtros y la paginacion se resuelven en
 * la consulta SQL (HU-3).
 */
@DataJpaTest
@Import({RepositorioPreguntasJpa.class, CombinadorFiltros.class, FiltroPorAutor.class, FiltroPorEstado.class, FiltroPorTema.class,
        FiltroPorCompetencia.class, FiltroPorDificultad.class, FiltroPorTexto.class})
class BusquedaPaginadaTest {

    @Autowired
    private RepositorioPreguntasJpa repository;

    @Autowired
    private CombinadorFiltros combinador;

    @BeforeEach
    void datos() {
        for (int i = 1; i <= 7; i++) {
            repository.guardar(PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                    "Estadistica", "Razonamiento cuantitativo", "MEDIA", "Graficas " + i)));
        }
        repository.guardar(PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                "Algebra", "Razonamiento cuantitativo", "ALTA", "Ecuaciones lineales")));
        repository.guardar(PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                "Argumentacion", "Lectura critica", "BAJA", "Tesis del autor")));

        Pregunta enviada = PreguntasDePrueba.pregunta(PreguntasDePrueba.conTemaYCompetencia(
                "Algebra", "Razonamiento cuantitativo", "BAJA", "Funciones"));
        Pregunta guardada = repository.guardar(enviada);
        guardada.enviarARevision(PreguntasDePrueba.AUTOR);
        repository.guardar(guardada);
    }

    private Pagina<Pregunta> buscar(CriteriosBusqueda c, int pagina, int tamano) {
        return repository.buscar(c, pagina, tamano);
    }

    private CriteriosBusqueda criterios(Long autor, CodigoEstado estado, String tema, String competencia,
                                        Dificultad dificultad, String texto) {
        return new CriteriosBusqueda(autor, estado, tema, competencia, dificultad, texto);
    }

    @Test
    void sinFiltrosDevuelveTodoPaginado() {
        Pagina<Pregunta> pagina = buscar(CriteriosBusqueda.vacios(), 0, 4);

        assertThat(pagina.totalElementos()).isEqualTo(10);
        assertThat(pagina.totalPaginas()).isEqualTo(3);
        assertThat(pagina.contenido()).hasSize(4);
        assertThat(combinador.contarAplicables(CriteriosBusqueda.vacios())).isZero();
    }

    @Test
    void laUltimaPaginaTraeElResto() {
        assertThat(buscar(CriteriosBusqueda.vacios(), 2, 4).contenido()).hasSize(2);
        assertThat(buscar(CriteriosBusqueda.vacios(), 3, 4).contenido()).isEmpty();
    }

    @Test
    void filtraPorTemaSinImportarMayusculas() {
        assertThat(buscar(criterios(null, null, "ESTADISTICA", null, null, null), 0, 50).totalElementos())
                .isEqualTo(7);
    }

    @Test
    void filtraPorCompetencia() {
        assertThat(buscar(criterios(null, null, null, "Lectura critica", null, null), 0, 50).contenido())
                .extracting(Pregunta::getTitulo).containsExactly("Tesis del autor");
    }

    @Test
    void filtraPorEstado() {
        assertThat(buscar(criterios(null, CodigoEstado.PENDIENTE_REVISION, null, null, null, null), 0, 50)
                .contenido()).extracting(Pregunta::getTitulo).containsExactly("Funciones");
    }

    @Test
    void combinaVariosFiltrosConY() {
        CriteriosBusqueda c = criterios(PreguntasDePrueba.AUTOR, CodigoEstado.BORRADOR, "algebra",
                "Razonamiento cuantitativo", Dificultad.ALTA, null);

        assertThat(combinador.contarAplicables(c)).isEqualTo(5);
        assertThat(buscar(c, 0, 50).contenido()).extracting(Pregunta::getTitulo)
                .containsExactly("Ecuaciones lineales");
    }

    @Test
    void textoLibreBuscaEnTituloEnunciadoYTema() {
        assertThat(buscar(criterios(null, null, null, null, null, "graficas 7"), 0, 50).contenido())
                .extracting(Pregunta::getTitulo).containsExactly("Graficas 7");
        assertThat(buscar(criterios(null, null, null, null, null, "argument"), 0, 50).totalElementos())
                .isEqualTo(1);
    }

    @Test
    void otroAutorNoVeLasPreguntasAjenas() {
        assertThat(buscar(criterios(99L, null, null, null, null, null), 0, 50).contenido()).isEmpty();
    }

    @Test
    void losComodinesDelTextoSeTratanComoTextoLiteral() {
        assertThat(buscar(criterios(null, null, null, null, null, "%"), 0, 50).contenido()).isEmpty();
        assertThat(List.of(buscar(criterios(null, null, null, null, null, "_"), 0, 50).totalElementos()))
                .containsExactly(0L);
    }

    @Test
    void elAdaptadorConservaTodoElAgregadoAlGuardarYLeer() {
        Pregunta original = PreguntasDePrueba.pregunta();

        Pregunta leida = repository.buscarPorId(repository.guardar(original).getId()).orElseThrow();

        assertThat(leida.getTitulo()).isEqualTo(original.getTitulo());
        assertThat(leida.getOpciones()).isEqualTo(original.getOpciones());
        assertThat(leida.getClasificacion()).isEqualTo(original.getClasificacion());
        assertThat(leida.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
        assertThat(leida.getVersion()).isEqualTo(1);
        assertThat(leida.getVersionAnteriorId()).isNull();
    }

    @Test
    void encuentraLaVersionSiguienteDeUnaPregunta() {
        Pregunta v1 = repository.guardar(PreguntasDePrueba.pregunta());
        Pregunta rechazada = PreguntasDePrueba.guardada(v1.getId(), CodigoEstado.RECHAZADA);
        Pregunta v2 = repository.guardar(rechazada.crearVersionMejorada(PreguntasDePrueba.AUTOR, null));

        assertThat(repository.buscarVersionSiguiente(v1.getId())).get()
                .satisfies(p -> {
                    assertThat(p.getId()).isEqualTo(v2.getId());
                    assertThat(p.getVersion()).isEqualTo(2);
                });
        assertThat(repository.buscarVersionSiguiente(v2.getId())).isEmpty();
    }

    @Test
    void ordenaDeLaMasRecienteALaMasAntigua() {
        Pagina<Pregunta> pagina = buscar(CriteriosBusqueda.vacios(), 0, 50);

        assertThat(pagina.contenido()).extracting(Pregunta::getFechaActualizacion)
                .isSortedAccordingTo(java.util.Comparator.reverseOrder());
    }
}
