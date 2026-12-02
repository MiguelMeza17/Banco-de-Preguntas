package co.unicauca.bancopreguntas.gateway.fachada;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

/**
 * Filtro de WebClient que reenvia a los microservicios el mismo JWT con el que llego la peticion
 * del usuario (token relay). Asi cada servicio aplica sus propias reglas por rol tambien en las
 * operaciones compuestas de la fachada.
 */
public final class ReenvioToken {

    private ReenvioToken() {
    }

    public static ExchangeFilterFunction filtro() {
        return (peticion, siguiente) -> ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(JwtAuthenticationToken.class::isInstance)
                .map(auth -> ((JwtAuthenticationToken) auth).getToken().getTokenValue())
                .map(token -> ClientRequest.from(peticion).headers(h -> h.setBearerAuth(token)).build())
                .defaultIfEmpty(peticion)
                .flatMap(siguiente::exchange);
    }

    /** Nombre de la cabecera, util en pruebas. */
    public static final String CABECERA = HttpHeaders.AUTHORIZATION;
}
