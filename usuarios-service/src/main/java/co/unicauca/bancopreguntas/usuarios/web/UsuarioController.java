package co.unicauca.bancopreguntas.usuarios.web;

import co.unicauca.bancopreguntas.usuarios.config.seguridad.UsuarioActual;
import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.service.UsuarioService;
import co.unicauca.bancopreguntas.usuarios.web.dto.CambiarEstadoUsuarioRequest;
import co.unicauca.bancopreguntas.usuarios.web.dto.RegistroRequest;
import co.unicauca.bancopreguntas.usuarios.web.dto.UsuarioResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Perfiles de usuario. La autenticacion la hace Keycloak; el registro de usuarios y roles lo hace
 * el administrador (por ejemplo desde Postman), y queda sincronizado con Keycloak.
 */
@RestController
@RequestMapping("/usuarios")
@Tag(name = "Usuarios", description = "Perfiles y roles enlazados con Keycloak")
public class UsuarioController {

    private final UsuarioService service;
    private final UsuarioActual usuario;

    public UsuarioController(UsuarioService service, UsuarioActual usuario) {
        this.service = service;
        this.usuario = usuario;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Registrar un usuario con su rol (crea tambien la cuenta en Keycloak)")
    public UsuarioResponse registrar(@RequestBody RegistroRequest request) {
        return UsuarioResponse.from(service.registrar(request.login(), request.nombreCompleto(),
                request.email(), request.rol(), request.password()));
    }

    @GetMapping("/yo")
    @Operation(summary = "Perfil del usuario autenticado (segun el token)")
    public UsuarioResponse yo(Authentication autenticacion) {
        try {
            return UsuarioResponse.from(service.buscar(usuario.id()));
        } catch (AccessDeniedException sinEnlace) {
            return UsuarioResponse.from(service.buscarPorLogin(autenticacion.getName()));
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un perfil")
    public UsuarioResponse buscar(@PathVariable Long id) {
        return UsuarioResponse.from(service.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Listar perfiles, opcionalmente por rol (por ejemplo, los revisores para asignar)")
    public List<UsuarioResponse> listar(@RequestParam(required = false) Rol rol) {
        return service.listar(rol).stream().map(UsuarioResponse::from).toList();
    }

    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Activar o desactivar un usuario (tambien en Keycloak)")
    public UsuarioResponse cambiarEstado(@PathVariable Long id, @RequestBody CambiarEstadoUsuarioRequest request) {
        return UsuarioResponse.from(service.cambiarEstado(id, request.estado()));
    }
}
