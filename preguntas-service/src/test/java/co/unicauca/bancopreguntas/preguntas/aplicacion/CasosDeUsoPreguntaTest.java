package co.unicauca.bancopreguntas.preguntas.aplicacion;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.ConsultarPreguntasCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CambiarEstadoPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.ConsultarPreguntasServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CrearPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CrearVersionMejoradaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.EditarPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.RegistrarResultadoRevisionServicio;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCambioDeEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCreada;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaEditada;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaEnviadaARevision;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaVersionada;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.CreadorPreguntaSeleccionMultiple;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FabricaPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.PreguntaInvalidaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.adaptador.PreguntaRequestAdapter;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.PreguntaRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba.AUTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Casos de uso de la capa de aplicacion con adaptadores en memoria. */
class CasosDeUsoPreguntaTest {

    private RepositorioEnMemoria repositorio;
    private PublicadorEnMemoria eventos;
    private FabricaPreguntas fabrica;
    private int transacciones;
    private UnidadDeTrabajo transaccion;

    @BeforeEach
    void setUp() {
        repositorio = new RepositorioEnMemoria();
        eventos = new PublicadorEnMemoria();
        fabrica = new FabricaPreguntas(List.of(new CreadorPreguntaSeleccionMultiple()));
        transacciones = 0;
        transaccion = new UnidadDeTrabajo() {
            @Override
            public <T> T ejecutar(Supplier<T> operacion) {
                transacciones++;
                return operacion.get();
            }
        };
    }

    private Pregunta creada() {
        return new CrearPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                .crear(new PreguntaRequestAdapter(PreguntasDePrueba.valida()), AUTOR);
    }


    private Pregunta guardadaEn(CodigoEstado estado) {
        Pregunta p = repositorio.guardar(PreguntasDePrueba.pregunta());
        Pregunta enEstado = PreguntasDePrueba.guardada(p.getId(), estado);
        return repositorio.guardar(enEstado);
    }

    @Nested
    class Crear {

        @Test
        void guardaEnBorradorDentroDeUnaTransaccionYPublicaPreguntaCreada() {
            Pregunta p = creada();

            assertThat(p.getId()).isNotNull();
            assertThat(p.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
            assertThat(transacciones).isEqualTo(1);
            assertThat(eventos.deTipo(PreguntaCreada.class)).singleElement()
                    .satisfies(e -> assertThat(e.autorId()).isEqualTo(AUTOR));
        }

        @Test
        void unaPreguntaInvalidaNoSeGuardaNiSeAnuncia() {
            PreguntaRequest v = PreguntasDePrueba.valida();
            PreguntaRequest sinOpciones = new PreguntaRequest(null, v.titulo(), v.contexto(), v.enunciado(),
                    null, null, null, null, "A", v.justificacion(), v.bibliografia(), v.competencia(), v.tema(),
                    v.subtema(), v.dificultad());

            assertThatThrownBy(() -> new CrearPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                    .crear(new PreguntaRequestAdapter(sinOpciones), AUTOR))
                    .isInstanceOf(PreguntaInvalidaException.class);
            assertThat(repositorio.datos).isEmpty();
            assertThat(eventos.publicados).isEmpty();
        }

        @Test
        void sinAutorNoSeCrea() {
            assertThatThrownBy(() -> new CrearPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                    .crear(new PreguntaRequestAdapter(PreguntasDePrueba.valida()), null))
                    .isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Nested
    class Editar {

        @Test
        void elAutorEditaEnBorradorYQuedaEnLaTraza() {
            Pregunta p = creada();
            PreguntaRequest cambios = PreguntasDePrueba.conTemaYCompetencia("Algebra", "RC", "ALTA", "Nuevo");

            Pregunta editada = new EditarPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                    .editar(p.getId(), new PreguntaRequestAdapter(cambios), AUTOR);

            assertThat(editada.getTitulo()).isEqualTo("Nuevo");
            assertThat(repositorio.buscarPorId(p.getId()).orElseThrow().getTema()).isEqualTo("Algebra");
            assertThat(eventos.deTipo(PreguntaEditada.class)).singleElement()
                    .satisfies(e -> assertThat(e.usuarioId()).isEqualTo(AUTOR));
        }

        @Test
        void otroUsuarioNoPuedeEditar() {
            Pregunta p = creada();

            assertThatThrownBy(() -> new EditarPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                    .editar(p.getId(), new PreguntaRequestAdapter(PreguntasDePrueba.valida()), 99L))
                    .isInstanceOf(ReglaNegocioException.class);
        }

        @Test
        void editarUnaInexistenteFalla() {
            assertThatThrownBy(() -> new EditarPreguntaServicio(repositorio, fabrica, eventos, transaccion)
                    .editar(404L, new PreguntaRequestAdapter(PreguntasDePrueba.valida()), AUTOR))
                    .isInstanceOf(PreguntaNoEncontradaException.class);
        }
    }

    @Nested
    class CambiarEstado {

        private CambiarEstadoPreguntaServicio servicio() {
            return new CambiarEstadoPreguntaServicio(repositorio, eventos, transaccion);
        }

        @Test
        void enviarARevisionPublicaElCambioDeEstadoYPreguntaEnviadaARevision() {
            Pregunta p = creada();
            eventos.publicados.clear();

            Pregunta enviada = servicio().cambiarEstado(p.getId(), CodigoEstado.PENDIENTE_REVISION, AUTOR);

            assertThat(enviada.getEstado()).isEqualTo(CodigoEstado.PENDIENTE_REVISION);
            assertThat(eventos.deTipo(PreguntaCambioDeEstado.class)).singleElement()
                    .satisfies(e -> assertThat(e.estadoNuevo()).isEqualTo("PENDIENTE_REVISION"));
            assertThat(eventos.deTipo(PreguntaEnviadaARevision.class)).hasSize(1);
        }

        @Test
        void losEstadosDeLaRevisionNoSePidenPorRest() {
            Pregunta p = creada();
            eventos.publicados.clear();

            for (CodigoEstado estado : new CodigoEstado[]{CodigoEstado.EN_REVISION, CodigoEstado.APROBADA,
                    CodigoEstado.RECHAZADA}) {
                assertThatThrownBy(() -> servicio().cambiarEstado(p.getId(), estado, AUTOR))
                        .isInstanceOf(ReglaNegocioException.class)
                        .hasMessageContaining("revision por pares");
            }
            assertThat(eventos.publicados).isEmpty();
        }

        @Test
        void sinEstadoDestinoEsUnError() {
            assertThatThrownBy(() -> servicio().cambiarEstado(1L, null, AUTOR))
                    .isInstanceOf(ReglaNegocioException.class);
        }

        @Test
        void publicarUnaAprobadaYArchivarla() {
            Pregunta p = guardadaEn(CodigoEstado.APROBADA);

            assertThat(servicio().cambiarEstado(p.getId(), CodigoEstado.PUBLICADA, 1L).getEstado())
                    .isEqualTo(CodigoEstado.PUBLICADA);
            assertThat(servicio().cambiarEstado(p.getId(), CodigoEstado.ARCHIVADA, 1L).getEstado())
                    .isEqualTo(CodigoEstado.ARCHIVADA);
        }

        @Test
        void elAutorRetomaUnaRechazada() {
            Pregunta p = guardadaEn(CodigoEstado.RECHAZADA);

            assertThat(servicio().cambiarEstado(p.getId(), CodigoEstado.BORRADOR, AUTOR).getEstado())
                    .isEqualTo(CodigoEstado.BORRADOR);
        }
    }

    @Nested
    class ResultadoRevision {

        private RegistrarResultadoRevisionServicio servicio() {
            return new RegistrarResultadoRevisionServicio(repositorio, eventos, transaccion);
        }

        @Test
        void alAsignarRevisoresPasaAEnRevisionYEsIdempotente() {
            Pregunta p = guardadaEn(CodigoEstado.PENDIENTE_REVISION);

            servicio().registrarInicioRevision(p.getId());
            servicio().registrarInicioRevision(p.getId());

            assertThat(repositorio.buscarPorId(p.getId()).orElseThrow().getEstado()).isEqualTo(CodigoEstado.EN_REVISION);
            assertThat(eventos.deTipo(PreguntaCambioDeEstado.class)).hasSize(1);
        }

        @Test
        void elDictamenAprobadoDejaLaPreguntaAprobada() {
            Pregunta p = guardadaEn(CodigoEstado.EN_REVISION);

            servicio().registrarDictamen(p.getId(), "APROBADA");

            assertThat(repositorio.buscarPorId(p.getId()).orElseThrow().getEstado()).isEqualTo(CodigoEstado.APROBADA);
        }

        @Test
        void elDictamenRechazadoDejaLaPreguntaRechazada() {
            Pregunta p = guardadaEn(CodigoEstado.EN_REVISION);

            servicio().registrarDictamen(p.getId(), "RECHAZADA");

            assertThat(repositorio.buscarPorId(p.getId()).orElseThrow().getEstado()).isEqualTo(CodigoEstado.RECHAZADA);
        }

        @Test
        void unDictamenRepetidoSeIgnora() {
            Pregunta p = guardadaEn(CodigoEstado.APROBADA);

            servicio().registrarDictamen(p.getId(), "RECHAZADA");

            assertThat(repositorio.buscarPorId(p.getId()).orElseThrow().getEstado()).isEqualTo(CodigoEstado.APROBADA);
            assertThat(eventos.publicados).isEmpty();
        }

        @Test
        void unDictamenDesconocidoSeRechaza() {
            Pregunta p = guardadaEn(CodigoEstado.EN_REVISION);

            assertThatThrownBy(() -> servicio().registrarDictamen(p.getId(), "QUIZAS"))
                    .isInstanceOf(ReglaNegocioException.class);
        }

        @Test
        void unaPreguntaInexistenteSeReporta() {
            assertThatThrownBy(() -> servicio().registrarInicioRevision(404L))
                    .isInstanceOf(PreguntaNoEncontradaException.class);
        }
    }

    @Nested
    class VersionMejorada {

        private CrearVersionMejoradaServicio servicio() {
            return new CrearVersionMejoradaServicio(repositorio, fabrica, eventos, transaccion);
        }

        @Test
        void creaLaVersionArchivaLaAnteriorYAnunciaPreguntaVersionada() {
            Pregunta rechazada = guardadaEn(CodigoEstado.RECHAZADA);
            PreguntaRequest corregida = PreguntasDePrueba.conTemaYCompetencia("Estadistica", "RC", "MEDIA", "Mejorada");

            Pregunta nueva = servicio().crearVersionMejorada(rechazada.getId(),
                    new PreguntaRequestAdapter(corregida), AUTOR, false);

            assertThat(nueva.getId()).isNotEqualTo(rechazada.getId());
            assertThat(nueva.getEstado()).isEqualTo(CodigoEstado.BORRADOR);
            assertThat(nueva.getTitulo()).isEqualTo("Mejorada");
            assertThat(nueva.getVersion()).isEqualTo(2);
            assertThat(repositorio.buscarPorId(rechazada.getId()).orElseThrow().getEstado())
                    .isEqualTo(CodigoEstado.ARCHIVADA);
            assertThat(eventos.deTipo(PreguntaVersionada.class)).singleElement().satisfies(e -> {
                assertThat(e.preguntaId()).isEqualTo(nueva.getId());
                assertThat(e.versionAnteriorId()).isEqualTo(rechazada.getId());
            });
            assertThat(eventos.deTipo(PreguntaEnviadaARevision.class)).isEmpty();
        }

        @Test
        void puedeReenviarseARevisionDeUnaVez() {
            Pregunta rechazada = guardadaEn(CodigoEstado.RECHAZADA);

            Pregunta nueva = servicio().crearVersionMejorada(rechazada.getId(), null, AUTOR, true);

            assertThat(nueva.getEstado()).isEqualTo(CodigoEstado.PENDIENTE_REVISION);
            assertThat(eventos.deTipo(PreguntaEnviadaARevision.class)).singleElement()
                    .satisfies(e -> assertThat(e.version()).isEqualTo(2));
        }

        @Test
        void contenidoMejoradoInvalidoNoCambiaNada() {
            Pregunta rechazada = guardadaEn(CodigoEstado.RECHAZADA);
            PreguntaRequest v = PreguntasDePrueba.valida();
            PreguntaRequest mala = new PreguntaRequest(null, v.titulo(), "", v.enunciado(), v.opcionA(), v.opcionB(),
                    v.opcionC(), v.opcionD(), "A", v.justificacion(), v.bibliografia(), v.competencia(), v.tema(),
                    v.subtema(), v.dificultad());

            assertThatThrownBy(() -> servicio().crearVersionMejorada(rechazada.getId(),
                    new PreguntaRequestAdapter(mala), AUTOR, false)).isInstanceOf(PreguntaInvalidaException.class);
            assertThat(repositorio.buscarPorId(rechazada.getId()).orElseThrow().getEstado())
                    .isEqualTo(CodigoEstado.RECHAZADA);
        }

        @Test
        void otroUsuarioNoPuedeVersionar() {
            Pregunta rechazada = guardadaEn(CodigoEstado.RECHAZADA);

            assertThatThrownBy(() -> servicio().crearVersionMejorada(rechazada.getId(), null, 99L, false))
                    .isInstanceOf(ReglaNegocioException.class);
        }
    }

    @Nested
    class Consultar {

        private ConsultarPreguntasServicio servicio() {
            return new ConsultarPreguntasServicio(repositorio, transaccion);
        }

        @Test
        void buscarUnaInexistenteFalla() {
            assertThatThrownBy(() -> servicio().buscar(404L)).isInstanceOf(PreguntaNoEncontradaException.class);
        }

        @Test
        void elTamanoDePaginaSeLimitaYLaPaginaNegativaEsCero() {
            for (int i = 0; i < 3; i++) {
                creada();
            }

            var pagina = servicio().buscar(CriteriosBusqueda.vacios(), -5, 1000);

            assertThat(pagina.pagina()).isZero();
            assertThat(pagina.tamano()).isEqualTo(ConsultarPreguntasCasoUso.TAMANO_MAXIMO_PAGINA);
            assertThat(pagina.contenido()).hasSize(3);
            assertThat(servicio().buscar(null, 0, 0).tamano()).isEqualTo(1);
        }

        @Test
        void lasVersionesSeDevuelvenDeLaPrimeraALaMasReciente() {
            Pregunta v1 = guardadaEn(CodigoEstado.RECHAZADA);
            CrearVersionMejoradaServicio versionar = new CrearVersionMejoradaServicio(repositorio, fabrica, eventos, transaccion);
            Pregunta v2 = versionar.crearVersionMejorada(v1.getId(), null, AUTOR, false);
            // la revision de la v2 tambien la rechaza (conservando el enlace con la v1)
            Pregunta v2Rechazada = conEnlace(v2.getId(), CodigoEstado.RECHAZADA, 2, v1.getId());
            Pregunta v3 = versionar.crearVersionMejorada(v2Rechazada.getId(), null, AUTOR, false);

            for (Long desde : new Long[]{v1.getId(), v2.getId(), v3.getId()}) {
                assertThat(servicio().versiones(desde)).extracting(Pregunta::getVersion).containsExactly(1, 2, 3);
            }
        }

        private Pregunta conEnlace(Long id, CodigoEstado estado, int version, Long anterior) {
            Pregunta base = PreguntasDePrueba.pregunta();
            return repositorio.guardar(new Pregunta.Builder()
                    .id(id).tipo(base.getTipo()).titulo(base.getTitulo()).contexto(base.getContexto())
                    .enunciado(base.getEnunciado()).opciones(base.getOpciones())
                    .respuestaCorrecta(base.getRespuestaCorrecta()).justificacion(base.getJustificacion())
                    .bibliografia(base.getBibliografia()).competencia(base.getCompetencia()).tema(base.getTema())
                    .subtema(base.getSubtema()).dificultad(base.getDificultad()).autorId(AUTOR).estado(estado)
                    .version(version, anterior).fechas(base.getFechaCreacion(), base.getFechaActualizacion())
                    .reconstituir());
        }
    }
}
