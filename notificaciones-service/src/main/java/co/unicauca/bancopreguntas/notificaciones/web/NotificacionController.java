package co.unicauca.bancopreguntas.notificaciones.web;

import co.unicauca.bancopreguntas.notificaciones.domain.Notificacion;
import co.unicauca.bancopreguntas.notificaciones.infraestructura.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.notificaciones.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Bandeja de avisos del usuario autenticado: el usuario y su rol se toman del token JWT. */
@RestController
@RequestMapping("/notificaciones")
public class NotificacionController {

    private static final List<String> ROLES = List.of("ADMINISTRADOR", "AUTOR", "REVISOR", "DOCENTE", "ESTUDIANTE");

    private final NotificacionService service;
    private final UsuarioActual usuario;

    public NotificacionController(NotificacionService service, UsuarioActual usuario) {
        this.service = service;
        this.usuario = usuario;
    }

    public record NotificacionResponse(Long id, String tipoEvento, Long preguntaId, String titulo, String mensaje,
                                       boolean leida, Instant fecha) {
        static NotificacionResponse from(Notificacion n) {
            return new NotificacionResponse(n.getId(), n.getTipoEvento(), n.getPreguntaId(), n.getTitulo(),
                    n.getMensaje(), n.isLeida(), n.getFecha());
        }
    }

    @GetMapping
    @Operation(summary = "Bandeja del usuario autenticado: sus avisos y los dirigidos a su rol")
    public List<NotificacionResponse> bandeja() {
        return service.bandeja(usuario.id(), rolPrincipal()).stream().map(NotificacionResponse::from).toList();
    }

    @PatchMapping("/{id}/leida")
    @Operation(summary = "Marcar un aviso propio como leido")
    public NotificacionResponse marcarLeida(@PathVariable Long id) {
        return NotificacionResponse.from(service.marcarLeida(id, usuario.id(), rolPrincipal()));
    }

    private String rolPrincipal() {
        return ROLES.stream().filter(usuario::tieneRol).findFirst().orElse(null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail noEncontrada(IllegalArgumentException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }
}
