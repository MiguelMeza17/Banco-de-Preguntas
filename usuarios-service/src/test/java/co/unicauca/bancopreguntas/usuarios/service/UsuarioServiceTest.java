package co.unicauca.bancopreguntas.usuarios.service;

import co.unicauca.bancopreguntas.usuarios.domain.EstadoUsuario;
import co.unicauca.bancopreguntas.usuarios.domain.ProveedorIdentidad;
import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    @Mock
    private ProveedorIdentidad identidad;

    private UsuarioService service;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(repository, identidad);
        lenient().when(repository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void registraElPerfilYCreaLaCuentaEnElProveedor() {
        when(identidad.crearCuenta(any(Usuario.class), eq("Clave#1"))).thenReturn("kc-123");

        Usuario usuario = service.registrar("ana", "Ana Ruiz", "ana@u.co", Rol.AUTOR, "Clave#1");

        assertThat(usuario.getLogin()).isEqualTo("ana");
        assertThat(usuario.getIdExterno()).isEqualTo("kc-123");
        assertThat(usuario.tieneCuentaEnlazada()).isTrue();
        assertThat(usuario.estaActivo()).isTrue();
    }

    @Test
    void siElProveedorFallaElRegistroFallaCon502() {
        when(identidad.crearCuenta(any(Usuario.class), anyString())).thenThrow(new ProveedorIdentidadException("caido"));

        assertThatThrownBy(() -> service.registrar("ana", "Ana Ruiz", null, Rol.AUTOR, "Clave#1"))
                .isInstanceOf(UsuarioException.class)
                .extracting("estadoHttp").isEqualTo(502);
    }

    @Test
    void noRegistraUnLoginRepetido() {
        when(repository.existsByLoginIgnoreCase("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.registrar("ana", "Ana", null, Rol.AUTOR, "Clave#1"))
                .isInstanceOf(UsuarioException.class)
                .extracting("estadoHttp").isEqualTo(409);
        verify(identidad, never()).crearCuenta(any(), any());
    }

    @Test
    void rechazaContrasenasDebilesAntesDeLlamarAlProveedor() {
        assertThatThrownBy(() -> service.registrar("ana", "Ana", null, Rol.AUTOR, "clave"))
                .isInstanceOf(UsuarioException.class)
                .hasMessageContaining("mayuscula")
                .hasMessageContaining("digito");
        verify(identidad, never()).crearCuenta(any(), any());
    }

    @Test
    void exigeLoginNombreYRol() {
        assertThatThrownBy(() -> service.registrarPerfil(" ", "Ana", null, Rol.AUTOR)).isInstanceOf(UsuarioException.class);
        assertThatThrownBy(() -> service.registrarPerfil("ana", "Ana", null, null)).isInstanceOf(UsuarioException.class);
    }

    @Test
    void buscarInexistenteResponde404() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        when(repository.findByLoginIgnoreCase("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(9L)).extracting("estadoHttp").isEqualTo(404);
        assertThatThrownBy(() -> service.buscarPorLogin("nadie")).extracting("estadoHttp").isEqualTo(404);
    }

    @Test
    void listaPorRol() {
        Usuario r = new Usuario("rev", "Revisor", null, Rol.REVISOR);
        when(repository.findByRolOrderByNombreCompleto(Rol.REVISOR)).thenReturn(List.of(r));

        assertThat(service.listar(Rol.REVISOR)).containsExactly(r);
    }

    @Test
    void desactivarUnUsuarioTambienDeshabilitaSuCuenta() {
        Usuario ana = new Usuario("ana", "Ana", null, Rol.AUTOR);
        when(repository.findById(5L)).thenReturn(Optional.of(ana));

        Usuario resultado = service.cambiarEstado(5L, EstadoUsuario.INACTIVO);

        assertThat(resultado.estaActivo()).isFalse();
        verify(identidad).sincronizarEstado(ana);
    }

    @Test
    void asegurarCuentaEnlazaElPerfilSiCambioElIdExterno() {
        Usuario ana = new Usuario("ana", "Ana", null, Rol.AUTOR);
        when(identidad.asegurarCuenta(ana, "Demo#2026")).thenReturn("kc-9");

        assertThat(service.asegurarCuenta(ana, "Demo#2026").getIdExterno()).isEqualTo("kc-9");
        verify(repository).save(ana);
    }
}
