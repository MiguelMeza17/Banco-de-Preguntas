package co.unicauca.bancopreguntas.notificaciones.web;

import co.unicauca.bancopreguntas.notificaciones.domain.Notificacion;
import co.unicauca.bancopreguntas.notificaciones.infraestructura.seguridad.SeguridadConfig;
import co.unicauca.bancopreguntas.notificaciones.infraestructura.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.notificaciones.service.NotificacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** La bandeja siempre es la del usuario del token (T8.3, T8.7). */
@WebMvcTest(NotificacionController.class)
@Import({SeguridadConfig.class, UsuarioActual.class})
class NotificacionControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private NotificacionService service;

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get("/notificaciones")).andExpect(status().isUnauthorized());
    }

    @Test
    void laBandejaUsaElUsuarioYElRolDelTokenAunqueSePidaOtro() throws Exception {
        when(service.bandeja(3L, "REVISOR")).thenReturn(List.of(
                Notificacion.paraUsuario(3L, "RevisoresAsignados", 1L, "Nueva pregunta", "Revise")));

        mvc.perform(get("/notificaciones").param("usuarioId", "1").param("rol", "ADMINISTRADOR")
                        .with(jwt().jwt(j -> j.claim("usuario_id", 3)).authorities(new SimpleGrantedAuthority("ROLE_REVISOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Nueva pregunta"));
        verify(service).bandeja(3L, "REVISOR");
    }
}
