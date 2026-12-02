package co.unicauca.bancopreguntas.usuarios.web.dto;

import co.unicauca.bancopreguntas.usuarios.domain.Usuario;

/** Vista publica del perfil: nunca incluye credenciales. */
public record UsuarioResponse(Long id, String login, String nombreCompleto, String email, String rol, String estado,
                              boolean cuentaEnlazada) {

    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getLogin(), u.getNombreCompleto(), u.getEmail(),
                u.getRol().name(), u.getEstado().name(), u.tieneCuentaEnlazada());
    }
}
