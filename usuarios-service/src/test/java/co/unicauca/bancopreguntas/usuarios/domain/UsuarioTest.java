package co.unicauca.bancopreguntas.usuarios.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UsuarioTest {

    @Test
    void unUsuarioNuevoEstaActivoYSinCuentaEnlazada() {
        Usuario u = new Usuario("ana", "Ana Maria Ruiz", "ana@u.co", Rol.AUTOR);

        assertThat(u.estaActivo()).isTrue();
        assertThat(u.tieneCuentaEnlazada()).isFalse();
        assertThat(u.getFechaRegistro()).isNotNull();
    }

    @Test
    void separaNombresYApellidosParaElProveedor() {
        Usuario u = new Usuario("ana", "  Ana Maria Ruiz ", null, Rol.AUTOR);
        Usuario solo = new Usuario("x", "Admin", null, Rol.ADMINISTRADOR);

        assertThat(u.nombres()).isEqualTo("Ana");
        assertThat(u.apellidos()).isEqualTo("Maria Ruiz");
        assertThat(solo.nombres()).isEqualTo("Admin");
        assertThat(solo.apellidos()).isEqualTo("Admin");
    }

    @Test
    void seEnlazaConUnIdExternoNoVacio() {
        Usuario u = new Usuario("ana", "Ana", null, Rol.AUTOR);

        u.enlazarCuenta("abc");

        assertThat(u.getIdExterno()).isEqualTo("abc");
        assertThatThrownBy(() -> u.enlazarCuenta(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cambiaDeEstado() {
        Usuario u = new Usuario("ana", "Ana", null, Rol.AUTOR);

        u.cambiarEstado(EstadoUsuario.INACTIVO);

        assertThat(u.estaActivo()).isFalse();
        assertThatThrownBy(() -> u.cambiarEstado(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validadorDeContrasenas() {
        ValidadorPassword v = new ValidadorPassword();

        assertThat(v.errores("Demo#2026")).isEmpty();
        assertThat(v.errores("")).containsExactly("La contrasena no puede estar vacia.");
        assertThat(v.errores("abc")).hasSize(4);
    }
}
