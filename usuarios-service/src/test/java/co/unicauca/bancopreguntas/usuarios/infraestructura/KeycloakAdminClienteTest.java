package co.unicauca.bancopreguntas.usuarios.infraestructura;

import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak.KeycloakAdminCliente;
import co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak.PropiedadesKeycloak;
import co.unicauca.bancopreguntas.usuarios.service.ProveedorIdentidadException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withCreatedEntity;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** El adaptador habla la API de administracion de Keycloak tal como la documenta Keycloak. */
class KeycloakAdminClienteTest {

    private static final String KC = "http://kc";
    private MockRestServiceServer servidor;
    private KeycloakAdminCliente cliente;
    private Usuario ana;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        servidor = MockRestServiceServer.bindTo(builder).build();
        cliente = new KeycloakAdminCliente(builder,
                new PropiedadesKeycloak(true, KC, "banco", "usuarios-service", "secreto", "Demo#2026"));
        ana = new Usuario("ana", "Ana Ruiz", "ana@u.co", Rol.AUTOR);
        ReflectionTestUtils.setField(ana, "id", 7L);
    }

    private void esperaToken() {
        servidor.expect(requestTo(KC + "/realms/banco/protocol/openid-connect/token"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("grant_type=client_credentials")))
                .andRespond(withSuccess("{\"access_token\":\"tk\"}", MediaType.APPLICATION_JSON));
    }

    private void esperaRol(String id) {
        servidor.expect(requestTo(KC + "/admin/realms/banco/roles/AUTOR"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer tk"))
                .andRespond(withSuccess("{\"id\":\"r1\",\"name\":\"AUTOR\"}", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(KC + "/admin/realms/banco/users/" + id + "/role-mappings/realm"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$[0].name").value("AUTOR"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
    }

    @Test
    void creaLaCuentaConElAtributoUsuarioIdLaContrasenaYElRol() {
        esperaToken();
        servidor.expect(requestTo(KC + "/admin/realms/banco/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.firstName").value("Ana"))
                .andExpect(jsonPath("$.lastName").value("Ruiz"))
                .andExpect(jsonPath("$.attributes.usuario_id[0]").value("7"))
                .andExpect(jsonPath("$.credentials[0].value").value("Clave#1"))
                .andRespond(withCreatedEntity(URI.create(KC + "/admin/realms/banco/users/abc-123")));
        esperaRol("abc-123");

        assertThat(cliente.crearCuenta(ana, "Clave#1")).isEqualTo("abc-123");
        servidor.verify();
    }

    @Test
    void asegurarUnaCuentaExistenteSoloActualizaElEnlace() {
        esperaToken();
        servidor.expect(requestTo(KC + "/admin/realms/banco/users?username=ana&exact=true"))
                .andRespond(withSuccess("[{\"id\":\"abc-123\",\"username\":\"ana\",\"firstName\":\"Ana\","
                        + "\"lastName\":\"Ruiz\",\"email\":\"ana@u.co\",\"attributes\":{\"usuario_id\":[\"3\"]}}]",
                        MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(KC + "/admin/realms/banco/users/abc-123"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.attributes.usuario_id[0]").value("7"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        esperaRol("abc-123");

        assertThat(cliente.asegurarCuenta(ana, "Demo#2026")).isEqualTo("abc-123");
        servidor.verify();
    }

    @Test
    void asegurarUnaCuentaInexistenteLaCrea() {
        esperaToken();
        servidor.expect(requestTo(KC + "/admin/realms/banco/users?username=ana&exact=true"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        servidor.expect(requestTo(KC + "/admin/realms/banco/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.credentials[0].value").value("Demo#2026"))
                .andRespond(withCreatedEntity(URI.create(KC + "/admin/realms/banco/users/nuevo")));
        esperaRol("nuevo");

        assertThat(cliente.asegurarCuenta(ana, "Demo#2026")).isEqualTo("nuevo");
        servidor.verify();
    }

    @Test
    void deshabilitaLaCuentaDeUnUsuarioInactivo() {
        ana.enlazarCuenta("abc-123");
        ana.cambiarEstado(co.unicauca.bancopreguntas.usuarios.domain.EstadoUsuario.INACTIVO);
        esperaToken();
        servidor.expect(requestTo(KC + "/admin/realms/banco/users/abc-123"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(jsonPath("$.enabled").value(false))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        cliente.sincronizarEstado(ana);
        servidor.verify();
    }

    @Test
    void siKeycloakRechazaSeLanzaUnaExcepcionDelProveedor() {
        servidor.expect(requestTo(KC + "/realms/banco/protocol/openid-connect/token"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> cliente.crearCuenta(ana, "Clave#1")).isInstanceOf(ProveedorIdentidadException.class);
    }
}
