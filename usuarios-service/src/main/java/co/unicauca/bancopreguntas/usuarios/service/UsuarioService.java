package co.unicauca.bancopreguntas.usuarios.service;

import co.unicauca.bancopreguntas.usuarios.domain.EstadoUsuario;
import co.unicauca.bancopreguntas.usuarios.domain.ProveedorIdentidad;
import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.domain.ValidadorPassword;
import co.unicauca.bancopreguntas.usuarios.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Casos de uso del contexto de Identidad (HU01). El registro crea el perfil local y la cuenta en
 * Keycloak en la misma operacion: si Keycloak falla, el perfil no se guarda.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final ProveedorIdentidad identidad;
    private final ValidadorPassword validador = new ValidadorPassword();

    public UsuarioService(UsuarioRepository repository, ProveedorIdentidad identidad) {
        this.repository = repository;
        this.identidad = identidad;
    }

    @Transactional
    public Usuario registrar(String login, String nombreCompleto, String email, Rol rol, String password) {
        List<String> errores = validador.errores(password);
        if (!errores.isEmpty()) {
            throw new UsuarioException(400, String.join(" ", errores));
        }
        Usuario usuario = registrarPerfil(login, nombreCompleto, email, rol);
        try {
            usuario.enlazarCuenta(identidad.crearCuenta(usuario, password));
        } catch (ProveedorIdentidadException e) {
            throw new UsuarioException(502, "No se pudo crear la cuenta en el proveedor de identidad: " + e.getMessage());
        }
        return repository.save(usuario);
    }

    /** Crea solo el perfil local (lo usan los datos de demostracion; la cuenta se sincroniza despues). */
    @Transactional
    public Usuario registrarPerfil(String login, String nombreCompleto, String email, Rol rol) {
        if (login == null || login.isBlank() || nombreCompleto == null || nombreCompleto.isBlank() || rol == null) {
            throw new UsuarioException(400, "Login, nombre completo y rol son obligatorios.");
        }
        if (repository.existsByLoginIgnoreCase(login.trim())) {
            throw new UsuarioException(409, "El login '" + login.trim() + "' ya existe.");
        }
        return repository.save(new Usuario(login.trim(), nombreCompleto.trim(),
                email == null || email.isBlank() ? null : email.trim(), rol));
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new UsuarioException(404, "No existe el usuario " + id + "."));
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorLogin(String login) {
        return repository.findByLoginIgnoreCase(login == null ? "" : login.trim())
                .orElseThrow(() -> new UsuarioException(404, "No existe el usuario '" + login + "'."));
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar(Rol rol) {
        return rol == null ? repository.findAll() : repository.findByRolOrderByNombreCompleto(rol);
    }

    /** El administrador activa o desactiva un usuario; en Keycloak la cuenta se habilita o deshabilita. */
    @Transactional
    public Usuario cambiarEstado(Long id, EstadoUsuario estado) {
        Usuario usuario = buscar(id);
        usuario.cambiarEstado(estado);
        Usuario guardado = repository.save(usuario);
        try {
            identidad.sincronizarEstado(guardado);
        } catch (ProveedorIdentidadException e) {
            throw new UsuarioException(502, "No se pudo actualizar la cuenta en el proveedor de identidad: " + e.getMessage());
        }
        return guardado;
    }

    /** Garantiza que el perfil tenga su cuenta enlazada (sincronizacion al arrancar). */
    @Transactional
    public Usuario asegurarCuenta(Usuario usuario, String passwordSiSeCrea) {
        String idExterno = identidad.asegurarCuenta(usuario, passwordSiSeCrea);
        if (idExterno != null && !idExterno.equals(usuario.getIdExterno())) {
            usuario.enlazarCuenta(idExterno);
            return repository.save(usuario);
        }
        return usuario;
    }
}
