package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest;

import co.unicauca.bancopreguntas.preguntas.PreguntasDePrueba;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CambiarEstadoPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.ConsultarPreguntasCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearVersionMejoradaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.EditarPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.Pagina;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.PreguntaInvalidaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.PreguntaNoEncontradaException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.ReglaNegocioException;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.infraestructura.config.seguridad.SeguridadConfig;
import co.unicauca.bancopreguntas.preguntas.infraestructura.config.seguridad.UsuarioActual;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Seguridad del adaptador REST (T8.3 y T8.7): JWT obligatorio, reglas por rol e identidad del token. */
@WebMvcTest(PreguntaController.class)
@Import({SeguridadConfig.class, UsuarioActual.class, ManejadorErrores.class})
class PreguntaControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockBean
    private CrearPreguntaCasoUso crear;
    @MockBean
    private EditarPreguntaCasoUso editar;
    @MockBean
    private ConsultarPreguntasCasoUso consultar;
    @MockBean
    private CambiarEstadoPreguntaCasoUso cambiarEstado;
    @MockBean
    private CrearVersionMejoradaCasoUso versionar;

    private static RequestPostProcessor como(String rol, Object usuarioId) {
        return jwt().jwt(j -> {
            j.claim("preferred_username", rol.toLowerCase());
            if (usuarioId != null) {
                j.claim("usuario_id", usuarioId);
            }
        }).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    private MockHttpServletRequestBuilder crearPregunta() throws Exception {
        return post("/preguntas").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(PreguntasDePrueba.valida()));
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(crearPregunta()).andExpect(status().isUnauthorized());
        mvc.perform(get("/preguntas/1")).andExpect(status().isUnauthorized());
        verify(crear, never()).crear(any(), any());
    }

    @Test
    void unRevisorNoPuedeCrearPreguntas() throws Exception {
        mvc.perform(crearPregunta().with(como("REVISOR", 3))).andExpect(status().isForbidden());
        verify(crear, never()).crear(any(), any());
    }

    @Test
    void elAutorCreaYElAutorSeTomaDelToken() throws Exception {
        when(crear.crear(any(), eq(2L))).thenReturn(PreguntasDePrueba.guardada(5L, CodigoEstado.BORRADOR));

        mvc.perform(crearPregunta().with(como("AUTOR", 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.estado").value("BORRADOR"))
                .andExpect(jsonPath("$.version").value(1));
        verify(crear).crear(any(), eq(2L));
    }

    @Test
    void elUsuarioIdTambienPuedeVenirComoTexto() throws Exception {
        when(crear.crear(any(), eq(2L))).thenReturn(PreguntasDePrueba.guardada(5L, CodigoEstado.BORRADOR));

        mvc.perform(crearPregunta().with(como("AUTOR", "2"))).andExpect(status().isCreated());
    }

    @Test
    void unTokenSinUsuarioIdEsRechazado() throws Exception {
        mvc.perform(crearPregunta().with(como("AUTOR", null))).andExpect(status().isForbidden());
    }

    @Test
    void soloElAdministradorPublica() throws Exception {
        String cuerpo = "{\"estado\":\"PUBLICADA\"}";
        mvc.perform(patch("/preguntas/5/estado").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .with(como("AUTOR", 2))).andExpect(status().isForbidden());

        when(cambiarEstado.cambiarEstado(5L, CodigoEstado.PUBLICADA, 1L))
                .thenReturn(PreguntasDePrueba.guardada(5L, CodigoEstado.PUBLICADA));
        mvc.perform(patch("/preguntas/5/estado").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .with(como("ADMINISTRADOR", 1))).andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PUBLICADA"));
    }

    @Test
    void unEstudianteSoloVePreguntasPublicadas() throws Exception {
        when(consultar.buscar(any(CriteriosBusqueda.class), anyInt(), anyInt()))
                .thenReturn(new Pagina<>(List.of(), 0, 10, 0, 0));

        mvc.perform(get("/preguntas").param("estado", "BORRADOR").with(como("ESTUDIANTE", 9)))
                .andExpect(status().isOk());

        ArgumentCaptor<CriteriosBusqueda> criterios = ArgumentCaptor.forClass(CriteriosBusqueda.class);
        verify(consultar).buscar(criterios.capture(), anyInt(), anyInt());
        assertThat(criterios.getValue().estado()).isEqualTo(CodigoEstado.PUBLICADA);
    }

    @Test
    void elAutorCreaUnaVersionMejorada() throws Exception {
        when(versionar.crearVersionMejorada(eq(5L), any(), eq(2L), eq(true)))
                .thenReturn(PreguntasDePrueba.guardada(6L, CodigoEstado.PENDIENTE_REVISION));

        mvc.perform(post("/preguntas/5/versiones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enviarARevision\":true}").with(como("AUTOR", 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE_REVISION"));
        mvc.perform(post("/preguntas/5/versiones").with(como("REVISOR", 3))).andExpect(status().isForbidden());
    }

    @Test
    void lasVersionesSeConsultan() throws Exception {
        when(consultar.versiones(5L)).thenReturn(List.of(PreguntasDePrueba.guardada(5L, CodigoEstado.ARCHIVADA)));

        mvc.perform(get("/preguntas/5/versiones").with(como("REVISOR", 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("ARCHIVADA"));
    }

    @Test
    void losErroresDelDominioSeTraducenAHttp() throws Exception {
        when(consultar.buscar(404L)).thenThrow(new PreguntaNoEncontradaException(404L));
        mvc.perform(get("/preguntas/404").with(como("AUTOR", 2))).andExpect(status().isNotFound());

        when(crear.crear(any(), anyLong())).thenThrow(new PreguntaInvalidaException(List.of("El contexto es obligatorio (RF-08).")));
        mvc.perform(crearPregunta().with(como("AUTOR", 2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0]").value("El contexto es obligatorio (RF-08)."));

        when(versionar.crearVersionMejorada(anyLong(), any(), anyLong(), anyBoolean()))
                .thenThrow(new ReglaNegocioException("Solo se puede mejorar una pregunta Rechazada."));
        mvc.perform(post("/preguntas/7/versiones").with(como("AUTOR", 2))).andExpect(status().isConflict());

        mvc.perform(patch("/preguntas/7/estado").contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"INVENTADO\"}").with(como("AUTOR", 2))).andExpect(status().isBadRequest());
    }
}
