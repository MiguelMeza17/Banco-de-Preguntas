package co.unicauca.bancopreguntas.preguntas.infraestructura.config.seguridad;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Traduce el JWT de Keycloak a la autenticacion de Spring Security: los roles de realm
 * ({@code realm_access.roles}) se convierten en autoridades {@code ROLE_<ROL>} y el nombre del
 * usuario es {@code preferred_username}.
 */
public class ConvertidorRolesKeycloak implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String CLAIM_ROLES = "realm_access";
    public static final String CLAIM_USUARIO = "preferred_username";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        return new JwtAuthenticationToken(jwt, autoridades(jwt), nombre(jwt));
    }

    static Collection<GrantedAuthority> autoridades(Jwt jwt) {
        Object acceso = jwt.getClaims().get(CLAIM_ROLES);
        if (!(acceso instanceof Map<?, ?> mapa) || !(mapa.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r.toString().toUpperCase(Locale.ROOT)))
                .toList();
    }

    private static String nombre(Jwt jwt) {
        String usuario = jwt.getClaimAsString(CLAIM_USUARIO);
        return usuario == null ? jwt.getSubject() : usuario;
    }
}
