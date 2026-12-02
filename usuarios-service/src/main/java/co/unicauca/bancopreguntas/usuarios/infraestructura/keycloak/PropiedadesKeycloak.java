package co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Conexion con la API de administracion de Keycloak. Se usa el cliente confidencial
 * {@code usuarios-service} (service account con permisos manage-users del realm).
 *
 * @param habilitado     false para trabajar sin Keycloak (pruebas): las cuentas no se crean
 * @param url            URL base de Keycloak, por ejemplo http://localhost:8180
 * @param realm          realm del sistema
 * @param clientId       cliente con service account
 * @param clientSecret   secreto del cliente
 * @param passwordDemo   contrasena de las cuentas de demostracion si hay que crearlas
 */
@ConfigurationProperties(prefix = "keycloak.admin")
public record PropiedadesKeycloak(boolean habilitado, String url, String realm, String clientId,
                                  String clientSecret, String passwordDemo) {
}
