package co.unicauca.bancopreguntas.revision.web;

import co.unicauca.bancopreguntas.revision.domain.EstadoRevision;
import co.unicauca.bancopreguntas.revision.domain.ProgresoRevision;
import co.unicauca.bancopreguntas.revision.domain.Revision;
import co.unicauca.bancopreguntas.revision.infraestructura.seguridad.SeguridadConfig;
import co.unicauca.bancopreguntas.revision.infraestructura.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.revision.service.AsignacionRevisionService;
import co.unicauca.bancopreguntas.revision.service.ConsultaRevisionService;
import co.unicauca.bancopreguntas.revision.service.EvaluacionRevisionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Seguridad y contrato REST de revision-service (T8.3, T8.7, T7.1 y T11.1). */
@WebMvcTest(RevisionController.class)
@Import({SeguridadConfig.class, UsuarioActual.class, ManejadorErrores.class})
class RevisionControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AsignacionRevisionService asignacion;
    @MockBean
    private EvaluacionRevisionService evaluacion;
    @MockBean
    private ConsultaRevisionService consulta;

    private static RequestPostProcessor como(String rol, long usuarioId) {
        return jwt().jwt(j -> j.claim("usuario_id", usuarioId)).authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/revisiones/mis-asignadas")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloElAdministradorAsignaRevisores() throws Exception {
        String cuerpo = "{\"preguntaId\":1,\"revisorIds\":[3]}";
        mvc.perform(post("/revisiones/asignar").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .with(como("AUTOR", 2))).andExpect(status().isForbidden());
        verify(asignacion, never()).asignarRevisores(any(), anyList());

        when(asignacion.asignarRevisores(1L, List.of(3L))).thenReturn(List.of(new Revision(1L, 3L)));
        mvc.perform(post("/revisiones/asignar").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .with(como("ADMINISTRADOR", 1))).andExpect(status().isCreated());
    }

    @Test
    void elRevisorEvaluaConSuIdentidadDelTokenYRecibeElDictamenFinal() throws Exception {
        Revision r = new Revision(1L, 3L);
        r.evaluar(3L, EstadoRevision.APROBADA, null);
        when(evaluacion.evaluar(eq(10L), eq(3L), eq(EstadoRevision.APROBADA), any())).thenReturn(r);
        when(evaluacion.progresoDe(1L)).thenReturn(ProgresoRevision.de(List.of(r)));

        mvc.perform(post("/revisiones/10/evaluar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resultado\":\"APROBADA\",\"revisorId\":99}").with(como("REVISOR", 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision.estado").value("APROBADA"))
                .andExpect(jsonPath("$.progreso.completa").value(true))
                .andExpect(jsonPath("$.progreso.dictamenFinal").value("APROBADA"));
        verify(evaluacion).evaluar(eq(10L), eq(3L), eq(EstadoRevision.APROBADA), any());
    }

    @Test
    void unAutorNoPuedeEvaluar() throws Exception {
        mvc.perform(post("/revisiones/10/evaluar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"resultado\":\"APROBADA\"}").with(como("AUTOR", 2))).andExpect(status().isForbidden());
    }

    @Test
    void unRevisorNoConsultaLasAsignacionesDeOtro() throws Exception {
        mvc.perform(get("/revisiones/mis-asignadas").param("revisorId", "4").with(como("REVISOR", 3)))
                .andExpect(status().isForbidden());

        when(consulta.asignadasA(3L, null)).thenReturn(List.of(new Revision(1L, 3L)));
        mvc.perform(get("/revisiones/mis-asignadas").with(como("REVISOR", 3)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].revisorId").value(3));
    }

    @Test
    void elHistorialTraeLasRevisionesYElProgreso() throws Exception {
        Revision rechazo = new Revision(1L, 3L);
        rechazo.evaluar(3L, EstadoRevision.RECHAZADA, "Distractor C implausible");
        when(consulta.historialDePregunta(1L)).thenReturn(List.of(rechazo));
        when(evaluacion.progresoDe(1L)).thenReturn(ProgresoRevision.de(List.of(rechazo)));

        mvc.perform(get("/revisiones/pregunta/1/historial").with(como("AUTOR", 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preguntaId").value(1))
                .andExpect(jsonPath("$.progreso.dictamenFinal").value("RECHAZADA"))
                .andExpect(jsonPath("$.revisiones[0].observaciones").value("Distractor C implausible"));
    }
}
