package co.unicauca.bancopreguntas.gateway.config;

import co.unicauca.bancopreguntas.gateway.fachada.BancoPreguntasFacade;
import co.unicauca.bancopreguntas.gateway.fachada.FachadaController;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

/** Primera barrera de seguridad (T8.2 y T8.7): token obligatorio y operaciones de administrador. */
@WebFluxTest(controllers = FachadaController.class, properties = "frontend.origen=http://localhost:3000")
@Import({SeguridadConfig.class, GatewayConfig.class})
class SeguridadGatewayTest {

    @Autowired
    private WebTestClient web;

    @MockBean
    private BancoPreguntasFacade fachada;

    @Test
    void sinTokenResponde401() {
        web.get().uri("/api/fachada/preguntas/1/detalle").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void unAutorNoPuedeAsignarRevisores() {
        web.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR")))
                .post().uri("/api/fachada/preguntas/1/revisores").bodyValue(Map.of("revisorIds", List.of(3)))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void elAdministradorAsignaRevisores() {
        when(fachada.asignarRevisores(anyLong(), any())).thenReturn(Flux.just(JsonNodeFactory.instance.objectNode()));

        web.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR")))
                .post().uri("/api/fachada/preguntas/1/revisores").bodyValue(Map.of("revisorIds", List.of(3)))
                .exchange().expectStatus().isCreated();
    }

    @Test
    void cualquierUsuarioAutenticadoConsultaElHistorial() {
        when(fachada.historialDeRevisiones(1L)).thenReturn(Mono.just(JsonNodeFactory.instance.objectNode()));

        web.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_AUTOR")))
                .get().uri("/api/fachada/preguntas/1/historial").exchange().expectStatus().isOk();
    }

    @Test
    void elPreflightCorsNoExigeToken() {
        web.options().uri("http://localhost:8080/api/fachada/preguntas/1/historial")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "GET")
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:3000");
    }

    @Test
    void losRolesDeKeycloakSeConviertenEnAutoridades() {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
                .claim("realm_access", Map.of("roles", List.of("revisor", "offline_access"))).build();

        assertThat(SeguridadConfig.RolesKeycloak.autoridades(jwt)).extracting(a -> a.getAuthority())
                .contains("ROLE_REVISOR", "ROLE_OFFLINE_ACCESS");
        Jwt sinRoles = Jwt.withTokenValue("t").header("alg", "none").claim("sub", "x").build();
        assertThat(SeguridadConfig.RolesKeycloak.autoridades(sinRoles)).isEmpty();
    }
}
