package co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak;

import co.unicauca.bancopreguntas.usuarios.domain.ProveedorIdentidad;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(PropiedadesKeycloak.class)
public class KeycloakConfig {

    @Bean
    public ProveedorIdentidad proveedorIdentidad(PropiedadesKeycloak props, RestClient.Builder builder) {
        return props.habilitado() ? new KeycloakAdminCliente(builder, props) : new ProveedorIdentidadDesactivado();
    }
}
