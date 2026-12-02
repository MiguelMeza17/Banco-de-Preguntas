package co.unicauca.bancopreguntas.preguntas.infraestructura.config.seguridad;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Identidad de quien hace la peticion, tomada del token y no del cuerpo: asi nadie puede actuar a
 * nombre de otro usuario. Keycloak incluye en el token el claim {@code usuario_id}, que enlaza la
 * cuenta de Keycloak con el perfil de usuarios-service.
 */
@Component
public class UsuarioActual {

    public static final String CLAIM_USUARIO_ID = "usuario_id";

    public Long id() {
        Jwt jwt = token();
        Object valor = jwt.getClaims().get(CLAIM_USUARIO_ID);
        if (valor instanceof Number n) {
            return n.longValue();
        }
        if (valor instanceof String s && !s.isBlank()) {
            try {
                return Long.valueOf(s.strip());
            } catch (NumberFormatException e) {
                throw new AccessDeniedException("El claim usuario_id del token no es valido.");
            }
        }
        throw new AccessDeniedException("El token no trae el claim usuario_id: la cuenta no esta enlazada.");
    }

    public boolean tieneRol(String rol) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + rol));
    }

    private static Jwt token() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new AccessDeniedException("La peticion no esta autenticada con un token JWT.");
    }
}
