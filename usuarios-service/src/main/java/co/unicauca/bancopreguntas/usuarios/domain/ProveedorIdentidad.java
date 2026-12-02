package co.unicauca.bancopreguntas.usuarios.domain;

/**
 * Puerto de salida hacia el sistema externo de identidad (Keycloak). El servicio de usuarios no
 * sabe como se guardan las credenciales ni como se emiten los tokens; solo pide que la cuenta
 * exista con el rol correcto y enlazada al perfil (atributo {@code usuario_id}).
 */
public interface ProveedorIdentidad {

    /** Crea la cuenta con la contrasena inicial y devuelve su identificador externo. */
    String crearCuenta(Usuario usuario, String password);

    /**
     * Garantiza que la cuenta exista y este enlazada; si no existe la crea con
     * {@code passwordSiSeCrea}. Devuelve el identificador externo.
     */
    String asegurarCuenta(Usuario usuario, String passwordSiSeCrea);

    /** Habilita o deshabilita la cuenta segun el estado del perfil. */
    void sincronizarEstado(Usuario usuario);
}
