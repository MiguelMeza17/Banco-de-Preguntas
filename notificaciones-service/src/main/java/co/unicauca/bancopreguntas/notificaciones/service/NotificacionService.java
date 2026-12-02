package co.unicauca.bancopreguntas.notificaciones.service;

import co.unicauca.bancopreguntas.notificaciones.domain.Notificacion;
import co.unicauca.bancopreguntas.notificaciones.domain.PreguntaConocida;
import co.unicauca.bancopreguntas.notificaciones.domain.RevisorAsignado;
import co.unicauca.bancopreguntas.notificaciones.evento.Eventos;
import co.unicauca.bancopreguntas.notificaciones.repository.NotificacionRepository;
import co.unicauca.bancopreguntas.notificaciones.repository.PreguntaConocidaRepository;
import co.unicauca.bancopreguntas.notificaciones.repository.RevisorAsignadoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Decide a quien avisar ante cada evento del sistema. Es el observador que reemplaza a la
 * notificacion directa del Corte 1: los demas servicios solo publican eventos.
 */
@Service
public class NotificacionService {

    public static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    private final NotificacionRepository notificaciones;
    private final PreguntaConocidaRepository preguntas;
    private final RevisorAsignadoRepository revisores;
    private final CanalNotificacion canal;

    public NotificacionService(NotificacionRepository notificaciones, PreguntaConocidaRepository preguntas,
                               RevisorAsignadoRepository revisores, CanalNotificacion canal) {
        this.notificaciones = notificaciones;
        this.preguntas = preguntas;
        this.revisores = revisores;
        this.canal = canal;
    }

    @Transactional
    public void alCrearPregunta(Eventos.PreguntaCreada e) {
        preguntas.save(new PreguntaConocida(e.preguntaId(), e.autorId(), e.titulo()));
    }

    @Transactional
    public List<Notificacion> alEnviarARevision(Eventos.PreguntaEnviadaARevision e) {
        preguntas.save(new PreguntaConocida(e.preguntaId(), e.autorId(), e.titulo()));
        String mensaje = e.esVersionMejorada()
                ? "La version " + e.version() + " (mejorada) de la pregunta \"" + e.titulo()
                + "\" espera la asignacion de revisores."
                : "La pregunta \"" + e.titulo() + "\" espera la asignacion de revisores.";
        return guardar(List.of(Notificacion.paraRol(ROL_ADMINISTRADOR, "PreguntaEnviadaARevision", e.preguntaId(),
                "Pregunta pendiente de revision", mensaje)));
    }

    @Transactional
    public List<Notificacion> alAsignarRevisores(Eventos.RevisoresAsignados e) {
        String titulo = tituloDe(e.preguntaId());
        List<Notificacion> nuevas = new ArrayList<>();
        for (Long revisorId : e.revisorIds()) {
            if (!revisores.existsByPreguntaIdAndRevisorId(e.preguntaId(), revisorId)) {
                revisores.save(new RevisorAsignado(e.preguntaId(), revisorId));
            }
            nuevas.add(Notificacion.paraUsuario(revisorId, "RevisoresAsignados", e.preguntaId(),
                    "Nueva pregunta para revisar",
                    "Se le asigno la revision de " + titulo + ". Encuentrela en \"Mis revisiones\"."));
        }
        return guardar(nuevas);
    }

    /** Avisa al autor y al administrador; si ya hay dictamen final, lo informa. */
    @Transactional
    public List<Notificacion> alEvaluarPregunta(Eventos.PreguntaEvaluada e) {
        String titulo = tituloDe(e.preguntaId());
        String dictamen = "El revisor " + e.revisorId() + " marco " + titulo + " como "
                + e.resultado().toLowerCase() + "."
                + (e.observaciones() == null ? "" : " Observaciones: " + e.observaciones());
        String cierre = e.revisionCompleta()
                ? " Revision completa: la pregunta quedo " + e.resultadoPregunta().toLowerCase() + "."
                : " Aun faltan revisores por evaluar.";
        if (e.revisionCompleta() && "RECHAZADA".equals(e.resultadoPregunta())) {
            cierre += " El autor puede revisar el historial y crear una version mejorada.";
        }

        List<Notificacion> nuevas = new ArrayList<>();
        Set<String> destinatarios = e.destinatarios() == null ? Set.of("AUTOR", ROL_ADMINISTRADOR) : e.destinatarios();
        Optional<PreguntaConocida> pregunta = preguntas.findById(e.preguntaId());
        if (destinatarios.contains("AUTOR") && pregunta.isPresent()) {
            nuevas.add(Notificacion.paraUsuario(pregunta.get().getAutorId(), "PreguntaEvaluada", e.preguntaId(),
                    "Su pregunta fue evaluada", dictamen + cierre));
        }
        if (destinatarios.contains(ROL_ADMINISTRADOR)) {
            nuevas.add(Notificacion.paraRol(ROL_ADMINISTRADOR, "PreguntaEvaluada", e.preguntaId(),
                    "Pregunta evaluada", dictamen + cierre));
        }
        return guardar(nuevas);
    }

    /**
     * HU-6: el autor saco una version mejorada. Se avisa a los revisores que evaluaron la version
     * anterior (para que vean como se atendieron sus observaciones), al administrador y al autor.
     */
    @Transactional
    public List<Notificacion> alVersionarPregunta(Eventos.PreguntaVersionada e) {
        preguntas.save(new PreguntaConocida(e.preguntaId(), e.autorId(), e.titulo()));
        String detalle = "Se creo la version " + e.version() + " de la pregunta \"" + e.titulo()
                + "\" a partir de la version rechazada (pregunta " + e.versionAnteriorId() + ").";

        Set<Long> revisoresPrevios = new LinkedHashSet<>();
        revisores.findByPreguntaId(e.versionAnteriorId()).forEach(r -> revisoresPrevios.add(r.getRevisorId()));

        List<Notificacion> nuevas = new ArrayList<>();
        for (Long revisorId : revisoresPrevios) {
            nuevas.add(Notificacion.paraUsuario(revisorId, "PreguntaVersionada", e.preguntaId(),
                    "Version mejorada de una pregunta que reviso", detalle
                            + " Sus observaciones se tuvieron en cuenta."));
        }
        nuevas.add(Notificacion.paraRol(ROL_ADMINISTRADOR, "PreguntaVersionada", e.preguntaId(),
                "Nueva version de una pregunta", detalle));
        nuevas.add(Notificacion.paraUsuario(e.autorId(), "PreguntaVersionada", e.preguntaId(),
                "Version mejorada creada", detalle + " La version anterior quedo archivada."));
        return guardar(nuevas);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> bandeja(Long usuarioId, String rol) {
        return notificaciones.bandeja(usuarioId, rol == null || rol.isBlank() ? null : rol.toUpperCase());
    }

    /** Solo el destinatario (el usuario o alguien con el rol destino) puede marcarla como leida. */
    @Transactional
    public Notificacion marcarLeida(Long id, Long usuarioId, String rol) {
        Notificacion n = notificaciones.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la notificacion " + id + "."));
        boolean propia = n.getUsuarioId() != null && n.getUsuarioId().equals(usuarioId);
        boolean deSuRol = n.getRol() != null && n.getRol().equalsIgnoreCase(rol);
        if (!propia && !deSuRol) {
            throw new AccessDeniedException("La notificacion " + id + " no es suya.");
        }
        n.marcarLeida();
        return notificaciones.save(n);
    }

    private String tituloDe(Long preguntaId) {
        return preguntas.findById(preguntaId)
                .map(p -> "la pregunta \"" + p.getTitulo() + "\"")
                .orElse("la pregunta " + preguntaId);
    }

    private List<Notificacion> guardar(List<Notificacion> nuevas) {
        List<Notificacion> guardadas = notificaciones.saveAll(nuevas);
        guardadas.forEach(canal::enviar);
        return guardadas;
    }
}
