package co.unicauca.bancopreguntas.usuarios.web.dto;

import co.unicauca.bancopreguntas.usuarios.domain.EstadoUsuario;

public record CambiarEstadoUsuarioRequest(EstadoUsuario estado) {
}
