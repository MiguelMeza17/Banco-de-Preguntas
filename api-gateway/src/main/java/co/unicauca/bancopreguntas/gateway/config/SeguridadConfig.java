package co.unicauca.bancopreguntas.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * El gateway es la primera barrera de seguridad: toda peticion a /api/** debe traer un JWT valido
 * de Keycloak, y las operaciones administrativas exigen el rol ADMINISTRADOR antes de llegar a los
 * servicios. El token se reenvia tal cual a cada microservicio, que lo vuelve a validar (defensa
 * en profundidad: un servicio nunca confia ciegamente en quien lo llama).
 */
@Configuration
@EnableWebFluxSecurity
public class SeguridadConfig {

    @Bean
    public SecurityWebFilterChain cadenaSeguridad(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(Customizer.withDefaults())
                .authorizeExchange(a -> a
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/actuator/health/**", "/actuator/health").permitAll()
                        .pathMatchers(HttpMethod.POST, "/api/usuarios").hasRole("ADMINISTRADOR")
                        .pathMatchers(HttpMethod.PATCH, "/api/usuarios/*/estado").hasRole("ADMINISTRADOR")
                        .pathMatchers(HttpMethod.POST, "/api/revisiones/asignar").hasRole("ADMINISTRADOR")
                        .pathMatchers(HttpMethod.POST, "/api/fachada/preguntas/*/revisores").hasRole("ADMINISTRADOR")
                        .pathMatchers("/api/auditoria/**").hasAnyRole("ADMINISTRADOR", "AUTOR")
                        .pathMatchers("/actuator/**").hasRole("ADMINISTRADOR")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(new RolesKeycloak())))
                .build();
    }

    /** Roles de realm de Keycloak ({@code realm_access.roles}) como autoridades ROLE_*. */
    static class RolesKeycloak implements Converter<Jwt, Mono<AbstractAuthenticationToken>> {

        @Override
        public Mono<AbstractAuthenticationToken> convert(Jwt jwt) {
            String nombre = jwt.getClaimAsString("preferred_username");
            return Mono.just(new JwtAuthenticationToken(jwt, autoridades(jwt), nombre == null ? jwt.getSubject() : nombre));
        }

        static Collection<GrantedAuthority> autoridades(Jwt jwt) {
            Object acceso = jwt.getClaims().get("realm_access");
            if (!(acceso instanceof Map<?, ?> mapa) || !(mapa.get("roles") instanceof Collection<?> roles)) {
                return List.of();
            }
            return roles.stream()
                    .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase(Locale.ROOT)))
                    .toList();
        }
    }
}
