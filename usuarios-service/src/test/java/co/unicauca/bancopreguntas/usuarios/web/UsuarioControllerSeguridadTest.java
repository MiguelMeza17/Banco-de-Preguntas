package co.unicauca.bancopreguntas.usuarios.web;

import co.unicauca.bancopreguntas.usuarios.config.seguridad.SeguridadConfig;
import co.unicauca.bancopreguntas.usuarios.config.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@Import({SeguridadConfig.class, UsuarioActual.class, ManejadorErrores.class})
class UsuarioControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private UsuarioService service;

    private static final String CUERPO = "{\"login\":\"nuevo\",\"nombreCompleto\":\"Nuevo Autor\","
            + "\"rol\":\"AUTOR\",\"password\":\"Clave#1\"}";

    @Test
    void elRegistroYaNoEsPublico() throws Exception {
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(CUERPO)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR")))).andExpect(status().isForbidden());
        verify(service, never()).registrar(any(), any(), any(), any(), any());
    }

    @Test
    void elAdministradorRegistraUsuarios() throws Exception {
        when(service.registrar("nuevo", "Nuevo Autor", null, Rol.AUTOR, "Clave#1"))
                .thenReturn(new Usuario("nuevo", "Nuevo Autor", null, Rol.AUTOR));

        mvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON).content(CUERPO)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("nuevo"));
    }

    @Test
    void yoDevuelveElPerfilDelToken() throws Exception {
        when(service.buscar(2L)).thenReturn(new Usuario("autor", "Autora", null, Rol.AUTOR));

        mvc.perform(get("/usuarios/yo").with(jwt().jwt(j -> j.claim("usuario_id", 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("AUTOR"));
    }

    @Test
    void yoSinEnlaceBuscaPorElNombreDeUsuario() throws Exception {
        when(service.buscarPorLogin("revisor1")).thenReturn(new Usuario("revisor1", "Revisor Uno", null, Rol.REVISOR));

        mvc.perform(get("/usuarios/yo").with(jwt().jwt(j -> j.subject("revisor1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("revisor1"));
    }
}
