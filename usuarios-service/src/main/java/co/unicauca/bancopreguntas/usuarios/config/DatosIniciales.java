package co.unicauca.bancopreguntas.usuarios.config;

import co.unicauca.bancopreguntas.usuarios.domain.Rol;
import co.unicauca.bancopreguntas.usuarios.domain.Usuario;
import co.unicauca.bancopreguntas.usuarios.infraestructura.keycloak.PropiedadesKeycloak;
import co.unicauca.bancopreguntas.usuarios.repository.UsuarioRepository;
import co.unicauca.bancopreguntas.usuarios.service.ProveedorIdentidadException;
import co.unicauca.bancopreguntas.usuarios.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Crea los perfiles de demostracion la primera vez (base vacia) y, al arrancar, sincroniza todos
 * los perfiles con Keycloak: cada cuenta debe existir, tener su rol y el atributo usuario_id. Si
 * Keycloak aun no responde (por ejemplo, arrancando en Docker) se reintenta en segundo plano.
 */
@Component
@Profile("!test")
public class DatosIniciales {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final Set<String> DEMO = Set.of("admin", "autor", "revisor1", "revisor2");
    private static final int REINTENTOS = 30;
    private static final long ESPERA_MS = 10_000;

    private final UsuarioRepository repository;
    private final UsuarioService service;
    private final PropiedadesKeycloak keycloak;

    public DatosIniciales(UsuarioRepository repository, UsuarioService service, PropiedadesKeycloak keycloak) {
        this.repository = repository;
        this.service = service;
        this.keycloak = keycloak;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alArrancar() {
        if (repository.count() == 0) {
            service.registrarPerfil("admin", "Administrador del banco", "admin@unicauca.edu.co", Rol.ADMINISTRADOR);
            service.registrarPerfil("autor", "Autora de preguntas", "autor@unicauca.edu.co", Rol.AUTOR);
            service.registrarPerfil("revisor1", "Revisor Uno", "revisor1@unicauca.edu.co", Rol.REVISOR);
            service.registrarPerfil("revisor2", "Revisora Dos", "revisor2@unicauca.edu.co", Rol.REVISOR);
            log.info("Perfiles de demostracion creados (admin, autor, revisor1, revisor2).");
        }
        if (keycloak.habilitado()) {
            Thread hilo = new Thread(this::sincronizarConReintentos, "sincronizacion-keycloak");
            hilo.setDaemon(true);
            hilo.start();
        }
    }

    void sincronizarConReintentos() {
        for (int intento = 1; intento <= REINTENTOS; intento++) {
            try {
                List<Usuario> todos = repository.findAll();
                for (Usuario u : todos) {
                    service.asegurarCuenta(u, DEMO.contains(u.getLogin()) ? keycloak.passwordDemo() : null);
                }
                log.info("Cuentas sincronizadas con Keycloak ({} usuarios).", todos.size());
                return;
            } catch (ProveedorIdentidadException | org.springframework.web.client.RestClientException e) {
                log.warn("Keycloak no disponible (intento {} de {}): {}", intento, REINTENTOS, e.getMessage());
                try {
                    Thread.sleep(ESPERA_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        log.error("No se pudo sincronizar con Keycloak; revise que este corriendo y el secreto del cliente.");
    }
}
