package co.unicauca.bancopreguntas.auditoria.web;

import co.unicauca.bancopreguntas.auditoria.infraestructura.seguridad.SeguridadConfig;
import co.unicauca.bancopreguntas.auditoria.service.AuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuditoriaController.class)
@Import(SeguridadConfig.class)
class AuditoriaControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private AuditoriaService service;

    @Test
    void laTrazaGeneralEsSoloDelAdministrador() throws Exception {
        when(service.buscar(any(), any(), any(), anyInt(), anyInt())).thenReturn(Page.empty());

        mvc.perform(get("/auditoria")).andExpect(status().isUnauthorized());
        mvc.perform(get("/auditoria").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/auditoria").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))))
                .andExpect(status().isOk());
    }

    @Test
    void elAutorConsultaLaTrazaDeUnaPregunta() throws Exception {
        when(service.trazaDePregunta(1L)).thenReturn(List.of());

        mvc.perform(get("/auditoria/preguntas/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR"))))
                .andExpect(status().isOk());
        mvc.perform(get("/auditoria/preguntas/1").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_REVISOR"))))
                .andExpect(status().isForbidden());
    }
}
