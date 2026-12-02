package co.unicauca.bancopreguntas.gateway.fachada;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** Token relay: la fachada llama a los servicios con el mismo JWT del usuario. */
class ReenvioTokenTest {

    private final AtomicReference<String> cabecera = new AtomicReference<>();

    private WebClient cliente() {
        return WebClient.builder()
                .filter(ReenvioToken.filtro())
                .exchangeFunction(req -> {
                    cabecera.set(req.headers().getFirst(ReenvioToken.CABECERA));
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                }).build();
    }

    @Test
    void agregaElBearerDelUsuarioAutenticado() {
        Jwt jwt = Jwt.withTokenValue("token-del-usuario").header("alg", "none").claim("sub", "autor").build();

        StepVerifier.create(cliente().get().uri("http://preguntas/preguntas/1").retrieve().toBodilessEntity()
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(new JwtAuthenticationToken(jwt))))
                .expectNextCount(1).verifyComplete();

        assertThat(cabecera.get()).isEqualTo("Bearer token-del-usuario");
    }

    @Test
    void sinAutenticacionNoAgregaNada() {
        StepVerifier.create(cliente().get().uri("http://preguntas/preguntas/1").retrieve().toBodilessEntity())
                .expectNextCount(1).verifyComplete();

        assertThat(cabecera.get()).isNull();
    }
}
