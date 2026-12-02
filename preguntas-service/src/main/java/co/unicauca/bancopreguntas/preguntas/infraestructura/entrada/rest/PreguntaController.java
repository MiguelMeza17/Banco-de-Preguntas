package co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CambiarEstadoPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.ConsultarPreguntasCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearVersionMejoradaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.EditarPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.dominio.busqueda.CriteriosBusqueda;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.infraestructura.config.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.adaptador.PreguntaRequestAdapter;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.CambiarEstadoRequest;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.PaginaResponse;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.PreguntaRequest;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.PreguntaResponse;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.VersionMejoradaRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Adaptador de entrada REST (arquitectura hexagonal): traduce HTTP a llamadas a los puertos de
 * entrada. No contiene reglas de negocio; solo autorizacion por rol y conversion de DTOs.
 */
@RestController
@RequestMapping("/preguntas")
@Tag(name = "Preguntas", description = "Autoria, ciclo de vida, consulta y versiones de preguntas")
public class PreguntaController {

    private final CrearPreguntaCasoUso crear;
    private final EditarPreguntaCasoUso editar;
    private final ConsultarPreguntasCasoUso consultar;
    private final CambiarEstadoPreguntaCasoUso cambiarEstado;
    private final CrearVersionMejoradaCasoUso versionar;
    private final UsuarioActual usuario;

    public PreguntaController(CrearPreguntaCasoUso crear, EditarPreguntaCasoUso editar,
                              ConsultarPreguntasCasoUso consultar, CambiarEstadoPreguntaCasoUso cambiarEstado,
                              CrearVersionMejoradaCasoUso versionar, UsuarioActual usuario) {
        this.crear = crear;
        this.editar = editar;
        this.consultar = consultar;
        this.cambiarEstado = cambiarEstado;
        this.versionar = versionar;
        this.usuario = usuario;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AUTOR')")
    @Operation(summary = "Crear una pregunta (HU-1)",
            description = "Aplica la validacion estructural (RF-08 a RF-13). La pregunta nace en Borrador y se "
                    + "publica el evento PreguntaCreada. El autor es el usuario del token.")
    @ApiResponse(responseCode = "201", description = "Pregunta creada")
    @ApiResponse(responseCode = "400", description = "La pregunta no cumple la validacion estructural")
    @ApiResponse(responseCode = "403", description = "El usuario no tiene rol AUTOR")
    public PreguntaResponse crear(@RequestBody PreguntaRequest request) {
        return PreguntaResponse.from(crear.crear(new PreguntaRequestAdapter(request), usuario.id()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('AUTOR')")
    @Operation(summary = "Editar una pregunta en Borrador (RF-06)")
    @ApiResponse(responseCode = "409", description = "La pregunta no esta en Borrador o el usuario no es el autor")
    public PreguntaResponse actualizar(@PathVariable Long id, @RequestBody PreguntaRequest request) {
        return PreguntaResponse.from(editar.editar(id, new PreguntaRequestAdapter(request), usuario.id()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar una pregunta")
    @ApiResponse(responseCode = "404", description = "No existe")
    public PreguntaResponse buscar(@PathVariable Long id) {
        return PreguntaResponse.from(consultar.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Listar preguntas con filtros y paginacion (HU-3, RF-07)",
            description = "Todos los filtros son opcionales y se combinan con AND. La pagina empieza en 0. "
                    + "Docentes y estudiantes solo ven preguntas publicadas.")
    public PaginaResponse<PreguntaResponse> listar(
            @RequestParam(required = false) Long autorId,
            @RequestParam(required = false) CodigoEstado estado,
            @RequestParam(required = false) String tema,
            @RequestParam(required = false) String competencia,
            @RequestParam(required = false) Dificultad dificultad,
            @RequestParam(required = false) String texto,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "10") int tamano) {
        CriteriosBusqueda criterios = new CriteriosBusqueda(autorId, estado, tema, competencia, dificultad, texto);
        if (soloPublicadas()) {
            criterios = criterios.conEstado(CodigoEstado.PUBLICADA);
        }
        return PaginaResponse.from(consultar.buscar(criterios, pagina, tamano), PreguntaResponse::from);
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('AUTOR', 'ADMINISTRADOR')")
    @Operation(summary = "Cambiar el estado de una pregunta (HU-2)",
            description = "PENDIENTE_REVISION (el autor envia a revision), BORRADOR (el autor retoma una "
                    + "rechazada), PUBLICADA (solo el administrador) o ARCHIVADA.")
    @ApiResponse(responseCode = "409", description = "Transicion no permitida desde el estado actual")
    public PreguntaResponse cambiarEstado(@PathVariable Long id, @RequestBody CambiarEstadoRequest request) {
        if (request.estado() == CodigoEstado.PUBLICADA && !usuario.tieneRol("ADMINISTRADOR")) {
            throw new AccessDeniedException("Solo el administrador publica preguntas en el banco.");
        }
        return PreguntaResponse.from(cambiarEstado.cambiarEstado(id, request.estado(), usuario.id()));
    }

    @PostMapping("/{id}/versiones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AUTOR')")
    @Operation(summary = "Crear una version mejorada de una pregunta rechazada (HU-6)",
            description = "La version anterior se archiva (no se borra) y la nueva arranca en Borrador, o en "
                    + "Pendiente de revision si enviarARevision es true. Publica PreguntaVersionada.")
    @ApiResponse(responseCode = "409", description = "La pregunta no esta Rechazada o el usuario no es el autor")
    public PreguntaResponse crearVersion(@PathVariable Long id, @RequestBody(required = false) VersionMejoradaRequest request) {
        VersionMejoradaRequest r = request == null ? new VersionMejoradaRequest(null, false) : request;
        return PreguntaResponse.from(versionar.crearVersionMejorada(id,
                r.contenido() == null ? null : new PreguntaRequestAdapter(r.contenido()),
                usuario.id(), r.enviarARevision()));
    }

    @GetMapping("/{id}/versiones")
    @Operation(summary = "Versiones de una pregunta, de la primera a la mas reciente (HU-6)")
    public List<PreguntaResponse> versiones(@PathVariable Long id) {
        return consultar.versiones(id).stream().map(PreguntaResponse::from).toList();
    }

    private boolean soloPublicadas() {
        return !usuario.tieneRol("AUTOR") && !usuario.tieneRol("ADMINISTRADOR") && !usuario.tieneRol("REVISOR");
    }
}
