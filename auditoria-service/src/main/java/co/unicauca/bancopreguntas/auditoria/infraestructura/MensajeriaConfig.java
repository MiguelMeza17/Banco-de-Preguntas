package co.unicauca.bancopreguntas.auditoria.infraestructura;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.jms.ConnectionFactory;
import org.springframework.boot.autoconfigure.jms.DefaultJmsListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.annotation.EnableJms;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.support.converter.SimpleMessageConverter;

/**
 * Suscripciones durables y compartidas a todos los topicos: si Auditoria esta caida los eventos
 * esperan en el bus y no se pierde ninguna entrada de la traza.
 */
@Configuration
@EnableJms
public class MensajeriaConfig {

    public static final String FABRICA_SUSCRIPCIONES = "fabricaSuscripciones";

    @Bean(name = FABRICA_SUSCRIPCIONES)
    public DefaultJmsListenerContainerFactory fabricaSuscripciones(ConnectionFactory connectionFactory,
                                                                   DefaultJmsListenerContainerFactoryConfigurer configurer) {
        DefaultJmsListenerContainerFactory fabrica = new DefaultJmsListenerContainerFactory();
        configurer.configure(fabrica, connectionFactory);
        fabrica.setMessageConverter(new SimpleMessageConverter());
        fabrica.setPubSubDomain(true);
        fabrica.setSubscriptionDurable(true);
        fabrica.setSubscriptionShared(true);
        fabrica.setSessionTransacted(true);
        return fabrica;
    }

    @Bean
    public OpenAPI apiAuditoria() {
        return new OpenAPI()
                .info(new Info().title("auditoria-service").version("0.3.0")
                        .description("Traza inmutable de los eventos del sistema (RF-29, RF-30, RNF-09)."))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
