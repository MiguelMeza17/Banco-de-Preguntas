package co.unicauca.bancopreguntas.usuarios.service;

/** El proveedor de identidad (Keycloak) no respondio o rechazo la operacion. */
public class ProveedorIdentidadException extends RuntimeException {

    public ProveedorIdentidadException(String mensaje) {
        super(mensaje);
    }

    public ProveedorIdentidadException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
