package co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak;

import co.unicauca.bancopreguntas.usuarios.domain.ProveedorIdentidad;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.service.ProveedorIdentidadException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador de salida que implementa {@link ProveedorIdentidad} con la API REST de administracion
 * de Keycloak. Cada cuenta lleva el atributo {@code usuario_id} (el id del perfil local), que un
 * mapper del realm copia al token, y el rol de realm que corresponde al perfil.
 */
public class KeycloakAdminCliente implements ProveedorIdentidad {

    public static final String ATRIBUTO_USUARIO_ID = "usuario_id";

    private final RestClient http;
    private final PropiedadesKeycloak props;

    public KeycloakAdminCliente(RestClient.Builder builder, PropiedadesKeycloak props) {
        this.http = builder.baseUrl(props.url()).build();
        this.props = props;
    }

    @Override
    public String crearCuenta(Usuario usuario, String password) {
        try {
            String token = token();
            String id = crear(token, usuario, password);
            asignarRol(token, id, usuario.getRol().name());
            return id;
        } catch (RestClientException e) {
            throw new ProveedorIdentidadException("Keycloak rechazo la creacion de " + usuario.getLogin()
                    + ": " + e.getMessage(), e);
        }
    }

    @Override
    public String asegurarCuenta(Usuario usuario, String passwordSiSeCrea) {
        try {
            String token = token();
            JsonNode existente = buscarPorUsername(token, usuario.getLogin());
            String id;
            if (existente == null) {
                id = crear(token, usuario, passwordSiSeCrea);
            } else {
                id = existente.path("id").asText();
                enlazar(token, id, existente, usuario);
            }
            asignarRol(token, id, usuario.getRol().name());
            return id;
        } catch (RestClientException e) {
            throw new ProveedorIdentidadException("No se pudo sincronizar " + usuario.getLogin() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void sincronizarEstado(Usuario usuario) {
        if (!usuario.tieneCuentaEnlazada()) {
            return;
        }
        try {
            http.put().uri("/admin/realms/{realm}/users/{id}", props.realm(), usuario.getIdExterno())
                    .header("Authorization", "Bearer " + token())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("enabled", usuario.estaActivo()))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new ProveedorIdentidadException("No se pudo cambiar el estado en Keycloak: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ llamadas a Keycloak

    String token() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", props.clientId());
        form.add("client_secret", props.clientSecret());
        JsonNode respuesta = http.post().uri("/realms/{realm}/protocol/openid-connect/token", props.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve().body(JsonNode.class);
        if (respuesta == null || !respuesta.hasNonNull("access_token")) {
            throw new ProveedorIdentidadException("Keycloak no entrego un token de administracion.");
        }
        return respuesta.get("access_token").asText();
    }

    private String crear(String token, Usuario u, String password) {
        Map<String, Object> cuenta = new HashMap<>();
        cuenta.put("username", u.getLogin());
        cuenta.put("enabled", u.estaActivo());
        cuenta.put("firstName", u.nombres());
        cuenta.put("lastName", u.apellidos());
        cuenta.put("email", u.getEmail() == null ? u.getLogin() + "@banco-preguntas.local" : u.getEmail());
        cuenta.put("emailVerified", true);
        cuenta.put("attributes", Map.of(ATRIBUTO_USUARIO_ID, List.of(String.valueOf(u.getId()))));
        if (password != null) {
            cuenta.put("credentials", List.of(Map.of("type", "password", "value", password, "temporary", false)));
        }
        ResponseEntity<Void> respuesta = http.post().uri("/admin/realms/{realm}/users", props.realm())
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuenta)
                .retrieve().toBodilessEntity();
        URI ubicacion = respuesta.getHeaders().getLocation();
        if (ubicacion == null) {
            JsonNode creada = buscarPorUsername(token, u.getLogin());
            if (creada == null) {
                throw new ProveedorIdentidadException("Keycloak no devolvio la cuenta creada.");
            }
            return creada.path("id").asText();
        }
        String ruta = ubicacion.getPath();
        return ruta.substring(ruta.lastIndexOf('/') + 1);
    }

    private JsonNode buscarPorUsername(String token, String username) {
        JsonNode lista = http.get()
                .uri(b -> b.path("/admin/realms/{realm}/users").queryParam("username", username)
                        .queryParam("exact", true).build(props.realm()))
                .header("Authorization", "Bearer " + token)
                .retrieve().body(JsonNode.class);
        return lista != null && lista.isArray() && !lista.isEmpty() ? lista.get(0) : null;
    }

    private void enlazar(String token, String id, JsonNode existente, Usuario u) {
        String actual = existente.path("attributes").path(ATRIBUTO_USUARIO_ID).path(0).asText(null);
        if (String.valueOf(u.getId()).equals(actual)) {
            return;
        }
        Map<String, Object> cambios = new HashMap<>();
        cambios.put("username", u.getLogin());
        cambios.put("firstName", existente.path("firstName").asText(u.nombres()));
        cambios.put("lastName", existente.path("lastName").asText(u.apellidos()));
        cambios.put("email", existente.path("email").asText(u.getEmail()));
        cambios.put("attributes", Map.of(ATRIBUTO_USUARIO_ID, List.of(String.valueOf(u.getId()))));
        http.put().uri("/admin/realms/{realm}/users/{id}", props.realm(), id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cambios)
                .retrieve().toBodilessEntity();
    }

    private void asignarRol(String token, String id, String rol) {
        JsonNode representacion = http.get().uri("/admin/realms/{realm}/roles/{rol}", props.realm(), rol)
                .header("Authorization", "Bearer " + token)
                .retrieve().body(JsonNode.class);
        http.post().uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", props.realm(), id)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(List.of(representacion))
                .retrieve().toBodilessEntity();
    }
}
