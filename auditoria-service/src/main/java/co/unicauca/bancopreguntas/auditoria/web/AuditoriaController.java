package co.unicauca.bancopreguntas.auditoria.web;

import co.unicauca.bancopreguntas.auditoria.domain.RegistroAuditoria;
import co.unicauca.bancopreguntas.auditoria.service.AuditoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/auditoria")
@Tag(name = "Auditoria", description = "Trazabilidad de las acciones sobre las preguntas")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    public record RegistroResponse(Long id, String tipoEvento, String contextoOrigen, Long preguntaId, Long usuarioId,
                                   String descripcion, Instant ocurridoEn) {
        static RegistroResponse from(RegistroAuditoria r) {
            return new RegistroResponse(r.getId(), r.getTipoEvento(), r.getContextoOrigen(), r.getPreguntaId(),
                    r.getUsuarioId(), r.getDescripcion(), r.getOcurridoEn());
        }
    }

    public record PaginaResponse(List<RegistroResponse> contenido, int pagina, int tamano, long totalElementos,
                                 int totalPaginas) {
        static PaginaResponse from(Page<RegistroAuditoria> p) {
            return new PaginaResponse(p.getContent().stream().map(RegistroResponse::from).toList(),
                    p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Consultar la traza con filtros opcionales (solo administrador)")
    public PaginaResponse buscar(@RequestParam(required = false) Long preguntaId,
                                 @RequestParam(required = false) Long usuarioId,
                                 @RequestParam(required = false) String tipo,
                                 @RequestParam(defaultValue = "0") int pagina,
                                 @RequestParam(defaultValue = "20") int tamano) {
        return PaginaResponse.from(service.buscar(preguntaId, usuarioId, tipo, pagina, tamano));
    }

    @GetMapping("/preguntas/{preguntaId}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'AUTOR')")
    @Operation(summary = "Traza completa de una pregunta en orden cronologico (RF-29, RF-30)")
    public List<RegistroResponse> trazaDePregunta(@PathVariable Long preguntaId) {
        return service.trazaDePregunta(preguntaId).stream().map(RegistroResponse::from).toList();
    }
}
