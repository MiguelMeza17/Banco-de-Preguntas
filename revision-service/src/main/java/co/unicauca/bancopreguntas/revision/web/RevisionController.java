package co.unicauca.bancopreguntas.revision.web;

import co.unicauca.bancopreguntas.revision.domain.EstadoRevision;
import co.unicauca.bancopreguntas.revision.domain.Revision;
import co.unicauca.bancopreguntas.revision.infraestructura.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.revision.service.AsignacionRevisionService;
import co.unicauca.bancopreguntas.revision.service.ConsultaRevisionService;
import co.unicauca.bancopreguntas.revision.service.EvaluacionRevisionService;
import co.unicauca.bancopreguntas.revision.web.dto.AsignarRevisionRequest;
import co.unicauca.bancopreguntas.revision.web.dto.EvaluacionResponse;
import co.unicauca.bancopreguntas.revision.web.dto.EvaluarRevisionRequest;
import co.unicauca.bancopreguntas.revision.web.dto.HistorialResponse;
import co.unicauca.bancopreguntas.revision.web.dto.ProgresoResponse;
import co.unicauca.bancopreguntas.revision.web.dto.RevisionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints del contexto de Revision por pares. El revisor que actua se toma del token JWT; el
 * administrador es el unico que asigna revisores.
 */
@RestController
@RequestMapping("/revisiones")
@Tag(name = "Revisiones", description = "Asignacion de revisores, evaluacion por pares e historial")
public class RevisionController {

    private final AsignacionRevisionService asignacionRevisionService;
    private final EvaluacionRevisionService evaluacionRevisionService;
    private final ConsultaRevisionService consultaRevisionService;
    private final UsuarioActual usuario;

    public RevisionController(AsignacionRevisionService asignacionRevisionService,
                              EvaluacionRevisionService evaluacionRevisionService,
                              ConsultaRevisionService consultaRevisionService,
                              UsuarioActual usuario) {
        this.asignacionRevisionService = asignacionRevisionService;
        this.evaluacionRevisionService = evaluacionRevisionService;
        this.consultaRevisionService = consultaRevisionService;
        this.usuario = usuario;
    }

    @PostMapping("/asignar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Asignar revisores a una pregunta (HU-4)", description = "Publica RevisoresAsignados.")
    public ResponseEntity<List<RevisionResponse>> asignar(@RequestBody AsignarRevisionRequest request) {
        List<Revision> asignaciones = asignacionRevisionService.asignarRevisores(
                request.preguntaId(), request.revisorIds());
        List<RevisionResponse> response = asignaciones.stream()
                .map(RevisionResponse::from)
                .toList();
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/mis-asignadas")
    @PreAuthorize("hasAnyRole('REVISOR', 'ADMINISTRADOR')")
    @Operation(summary = "Preguntas asignadas a un revisor (T5.2)",
            description = "Sin revisorId devuelve las del usuario del token. Un revisor solo consulta las suyas.")
    public List<RevisionResponse> misAsignadas(@RequestParam(required = false) Long revisorId,
                                               @RequestParam(required = false) EstadoRevision estado) {
        Long propio = usuario.id();
        Long consultado = revisorId == null ? propio : revisorId;
        if (!consultado.equals(propio) && !usuario.tieneRol("ADMINISTRADOR")) {
            throw new AccessDeniedException("Un revisor solo puede consultar sus propias asignaciones.");
        }
        return consultaRevisionService.asignadasA(consultado, estado).stream().map(RevisionResponse::from).toList();
    }

    @GetMapping
    @Operation(summary = "Revisiones de una pregunta (RF-19)")
    public List<RevisionResponse> historial(@RequestParam Long preguntaId) {
        return consultaRevisionService.historialDePregunta(preguntaId).stream().map(RevisionResponse::from).toList();
    }

    @GetMapping("/pregunta/{preguntaId}/historial")
    @Operation(summary = "Historial de revisiones y observaciones de una pregunta (HU-6, T7.1)",
            description = "Ordenado por fecha de asignacion, con el progreso y el dictamen final si ya lo hay.")
    public HistorialResponse historialCompleto(@PathVariable Long preguntaId) {
        List<RevisionResponse> revisiones = consultaRevisionService.historialDePregunta(preguntaId).stream()
                .map(RevisionResponse::from).toList();
        return new HistorialResponse(preguntaId,
                ProgresoResponse.from(evaluacionRevisionService.progresoDe(preguntaId)), revisiones);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una revision")
    public RevisionResponse buscar(@PathVariable Long id) {
        return RevisionResponse.from(consultaRevisionService.buscar(id));
    }

    @PostMapping("/{id}/iniciar")
    @PreAuthorize("hasRole('REVISOR')")
    @Operation(summary = "El revisor abre la pregunta: ASIGNADA pasa a EN_REVISION")
    public RevisionResponse iniciar(@PathVariable Long id) {
        return RevisionResponse.from(consultaRevisionService.iniciar(id, usuario.id()));
    }

    /**
     * El revisor aprueba o rechaza la pregunta de la revision indicada.
     * Responde 200 con la revision evaluada y el progreso de la pregunta, 404 si no existe y 409 si
     * se incumple una regla.
     */
    @PostMapping("/{id}/evaluar")
    @PreAuthorize("hasRole('REVISOR')")
    @Operation(summary = "Aprobar o rechazar con observaciones (T5.3)",
            description = "Publica PreguntaEvaluada. La respuesta incluye el progreso: si la revision quedo "
                    + "completa trae el dictamen final de la pregunta.")
    public EvaluacionResponse evaluar(@PathVariable Long id, @RequestBody EvaluarRevisionRequest request) {
        Revision evaluada = evaluacionRevisionService.evaluar(
                id, usuario.id(), request.resultado(), request.observaciones());
        return new EvaluacionResponse(RevisionResponse.from(evaluada),
                ProgresoResponse.from(evaluacionRevisionService.progresoDe(evaluada.getPreguntaId())));
    }
}
