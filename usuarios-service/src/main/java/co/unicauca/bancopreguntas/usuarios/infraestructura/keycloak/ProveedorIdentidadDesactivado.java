package co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak;

import co.unicauca.bancopreguntas.usuarios.domain.ProveedorIdentidad;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Se usa cuando {@code keycloak.admin.habilitado=false}: el perfil se guarda pero la cuenta no se
 * crea (util en pruebas o si las cuentas se crean a mano en la consola de Keycloak).
 */
public class ProveedorIdentidadDesactivado implements ProveedorIdentidad {

    private static final Logger log = LoggerFactory.getLogger(ProveedorIdentidadDesactivado.class);

    @Override
    public String crearCuenta(Usuario usuario, String password) {
        log.warn("Keycloak deshabilitado: la cuenta de {} no se creo.", usuario.getLogin());
        return "local-" + usuario.getLogin();
    }

    @Override
    public String asegurarCuenta(Usuario usuario, String passwordSiSeCrea) {
        return usuario.getIdExterno();
    }

    @Override
    public void sincronizarEstado(Usuario usuario) {
        // nada que sincronizar
    }
}
