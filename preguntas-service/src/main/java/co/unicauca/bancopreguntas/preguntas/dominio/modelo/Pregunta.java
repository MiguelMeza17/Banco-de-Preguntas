package co.unicauca.bancopreguntas.preguntas.dominio.modelo;

import co.unicauca.bancopreguntas.preguntas.dominio.evento.EventoDominio;
import co.unicauca.bancopreguntas.preguntas.dominio.evento.PreguntaCambioDeEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.EstadoPregunta;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Raiz del agregado Pregunta (DDD). Es Java puro: no conoce JPA, Spring ni HTTP; la persistencia
 * la resuelve un adaptador de salida que traduce entre este modelo y su entidad.
 * <p>
 * Protege sus invariantes:
 * <ul>
 *     <li>Solo cambia por medio de sus metodos de negocio (no expone setters).</li>
 *     <li>El ciclo de vida lo decide el patron State ({@link EstadoPregunta}, RF-14 y RF-15).</li>
 *     <li>Solo el autor edita, envia a revision o crea una version mejorada.</li>
 *     <li>Nunca se borra: se archiva y se versiona para conservar la trazabilidad (RNF-16).</li>
 * </ul>
 * Cada cambio de estado se registra como evento de dominio; el caso de uso los extrae y los
 * publica despues de guardar.
 */
public class Pregunta {

    public static final int VERSION_INICIAL = 1;

    private Long id;
    private TipoPregunta tipo;
    private String titulo;
    private String contexto;
    private String enunciado;
    private Opciones opciones;
    private String respuestaCorrecta;
    private String justificacion;
    private String bibliografia;
    private Clasificacion clasificacion;
    private CodigoEstado estado;
    private Long autorId;
    private int version;
    private Long versionAnteriorId;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;

    private final transient List<EventoDominio> eventos = new ArrayList<>();

    private Pregunta() {
    }

    // ------------------------------------------------------------------ ciclo de vida (State)

    /** Solo el autor envia su pregunta a revision (HU-2: Borrador -> Pendiente de revision). */
    public void enviarARevision(Long usuarioId) {
        exigirAutor(usuarioId, "enviar a revision");
        transicionar(EstadoPregunta::enviarARevision, usuarioId);
    }

    /** Se asignaron revisores: Pendiente de revision -> En revision. */
    public void iniciarRevision() {
        transicionar(EstadoPregunta::iniciarRevision, null);
    }

    /** Dictamen final de la revision por pares (lo decide el contexto de Revision). */
    public void registrarDictamen(Dictamen dictamen) {
        if (dictamen == null) {
            throw new ReglaNegocioException("Debe indicar el dictamen de la revision.");
        }
        switch (dictamen) {
            case APROBADA -> aprobar();
            case RECHAZADA -> rechazar();
        }
    }

    public void aprobar() {
        transicionar(EstadoPregunta::aprobar, null);
    }

    public void rechazar() {
        transicionar(EstadoPregunta::rechazar, null);
    }

    /** El autor retoma una pregunta rechazada para corregirla. */
    public void devolverABorrador(Long usuarioId) {
        exigirAutor(usuarioId, "devolver a borrador");
        transicionar(EstadoPregunta::devolverABorrador, usuarioId);
    }

    public void publicar(Long usuarioId) {
        transicionar(EstadoPregunta::publicar, usuarioId);
    }

    public void archivar(Long usuarioId) {
        transicionar(EstadoPregunta::archivar, usuarioId);
    }

    /**
     * Reemplaza el contenido con el de {@code cambios}, conservando id, autor, estado, version y
     * fechas. Solo el autor puede editar y solo si el estado lo permite (RF-06: en Borrador).
     */
    public void actualizarContenido(Pregunta cambios, Long usuarioId) {
        exigirAutor(usuarioId, "editar");
        if (!comportamiento().permiteEdicion()) {
            throw new ReglaNegocioException(
                    "Solo se puede editar una pregunta en estado Borrador; esta en " + estado.getNombre() + ".");
        }
        copiarContenidoDe(cambios);
        this.fechaActualizacion = Instant.now();
    }

    // ------------------------------------------------------------------ versionado (HU-6, Prototype)

    /**
     * HU-6: a partir de una pregunta rechazada el autor saca una version mejorada.
     * <p>
     * Patron Prototype (GoF, creacional): la nueva version nace como copia de esta (el prototipo)
     * y luego recibe el contenido mejorado. Asi no se repite la construccion completa y se
     * conservan los datos que no cambian (tipo, autor, clasificacion si no se modifica).
     * <p>
     * La version anterior se archiva (no se borra: RNF-16) y la nueva arranca en Borrador con el
     * numero de version siguiente y el enlace a la anterior, para reconstruir el historial.
     *
     * @param usuarioId       quien lo solicita (debe ser el autor)
     * @param contenidoMejorado pregunta ya validada con el contenido corregido; si es nula se copia
     *                          el contenido actual para editarlo despues
     */
    public Pregunta crearVersionMejorada(Long usuarioId, Pregunta contenidoMejorado) {
        exigirAutor(usuarioId, "crear una version mejorada");
        if (estado != CodigoEstado.RECHAZADA) {
            throw new ReglaNegocioException("Solo se puede mejorar una pregunta Rechazada; esta en "
                    + estado.getNombre() + ".");
        }
        if (id == null) {
            throw new ReglaNegocioException("La pregunta debe estar guardada antes de versionarla.");
        }
        Pregunta nueva = clonar();
        if (contenidoMejorado != null) {
            nueva.copiarContenidoDe(contenidoMejorado);
        }
        archivar(usuarioId);
        return nueva;
    }

    /** Copia profunda del prototipo como nueva version en Borrador (sin id ni eventos). */
    Pregunta clonar() {
        Instant ahora = Instant.now();
        Pregunta copia = new Pregunta();
        copia.tipo = tipo;
        copia.copiarContenidoDe(this);
        copia.estado = CodigoEstado.BORRADOR;
        copia.autorId = autorId;
        copia.version = version + 1;
        copia.versionAnteriorId = id;
        copia.fechaCreacion = ahora;
        copia.fechaActualizacion = ahora;
        return copia;
    }

    private void copiarContenidoDe(Pregunta otra) {
        this.titulo = otra.titulo;
        this.contexto = otra.contexto;
        this.enunciado = otra.enunciado;
        this.opciones = otra.opciones;
        this.respuestaCorrecta = otra.respuestaCorrecta;
        this.justificacion = otra.justificacion;
        this.bibliografia = otra.bibliografia;
        this.clasificacion = otra.clasificacion;
    }

    public boolean esVersionMejorada() {
        return versionAnteriorId != null;
    }

    // ------------------------------------------------------------------ eventos de dominio

    /** Entrega y vacia los eventos registrados desde la ultima extraccion. */
    public List<EventoDominio> extraerEventos() {
        List<EventoDominio> pendientes = List.copyOf(eventos);
        eventos.clear();
        return pendientes;
    }

    // ------------------------------------------------------------------ internos

    public EstadoPregunta comportamiento() {
        return estado.comportamiento();
    }

    private void transicionar(UnaryOperator<EstadoPregunta> accion, Long usuarioId) {
        CodigoEstado anterior = estado;
        this.estado = accion.apply(comportamiento()).codigo();
        this.fechaActualizacion = Instant.now();
        if (id != null) {
            eventos.add(new PreguntaCambioDeEstado(id, usuarioId, anterior.name(), estado.name(), fechaActualizacion));
        }
    }

    private void exigirAutor(Long usuarioId, String accion) {
        if (usuarioId == null || !usuarioId.equals(autorId)) {
            throw new ReglaNegocioException("Solo el autor de la pregunta puede " + accion + ".");
        }
    }

    // ------------------------------------------------------------------ getters

    public Long getId() {
        return id;
    }

    public TipoPregunta getTipo() {
        return tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getContexto() {
        return contexto;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public Opciones getOpciones() {
        return opciones;
    }

    public String getRespuestaCorrecta() {
        return respuestaCorrecta;
    }

    public String getJustificacion() {
        return justificacion;
    }

    public String getBibliografia() {
        return bibliografia;
    }

    public Clasificacion getClasificacion() {
        return clasificacion;
    }

    public String getCompetencia() {
        return clasificacion == null ? null : clasificacion.competencia();
    }

    public String getTema() {
        return clasificacion == null ? null : clasificacion.tema();
    }

    public String getSubtema() {
        return clasificacion == null ? null : clasificacion.subtema();
    }

    public Dificultad getDificultad() {
        return clasificacion == null ? null : clasificacion.dificultad();
    }

    public CodigoEstado getEstado() {
        return estado;
    }

    public Long getAutorId() {
        return autorId;
    }

    public int getVersion() {
        return version;
    }

    public Long getVersionAnteriorId() {
        return versionAnteriorId;
    }

    public Instant getFechaCreacion() {
        return fechaCreacion;
    }

    public Instant getFechaActualizacion() {
        return fechaActualizacion;
    }

    // ------------------------------------------------------------------ Builder

    /**
     * Patron Builder (heredado del Corte 1). Lo usan los creadores del Factory Method para armar
     * una pregunta nueva paso a paso ({@link #build()}: nace en Borrador, version 1) y el adaptador
     * de persistencia para reconstituirla tal como estaba guardada ({@link #reconstituir()}).
     */
    public static class Builder {
        private final Pregunta p = new Pregunta();
        private String competencia;
        private String tema;
        private String subtema;
        private Dificultad dificultad;

        public Builder tipo(TipoPregunta tipo) {
            p.tipo = tipo;
            return this;
        }

        public Builder titulo(String titulo) {
            p.titulo = titulo;
            return this;
        }

        public Builder contexto(String contexto) {
            p.contexto = contexto;
            return this;
        }

        public Builder enunciado(String enunciado) {
            p.enunciado = enunciado;
            return this;
        }

        public Builder opciones(Opciones opciones) {
            p.opciones = opciones;
            return this;
        }

        public Builder respuestaCorrecta(String respuestaCorrecta) {
            p.respuestaCorrecta = respuestaCorrecta;
            return this;
        }

        public Builder justificacion(String justificacion) {
            p.justificacion = justificacion;
            return this;
        }

        public Builder bibliografia(String bibliografia) {
            p.bibliografia = bibliografia;
            return this;
        }

        public Builder competencia(String competencia) {
            this.competencia = competencia;
            return this;
        }

        public Builder tema(String tema) {
            this.tema = tema;
            return this;
        }

        public Builder subtema(String subtema) {
            this.subtema = subtema;
            return this;
        }

        public Builder dificultad(Dificultad dificultad) {
            this.dificultad = dificultad;
            return this;
        }

        public Builder autorId(Long autorId) {
            p.autorId = autorId;
            return this;
        }

        // --- solo para reconstituir desde la persistencia

        public Builder id(Long id) {
            p.id = id;
            return this;
        }

        public Builder estado(CodigoEstado estado) {
            p.estado = estado;
            return this;
        }

        public Builder version(int version, Long versionAnteriorId) {
            p.version = version;
            p.versionAnteriorId = versionAnteriorId;
            return this;
        }

        public Builder fechas(Instant creacion, Instant actualizacion) {
            p.fechaCreacion = creacion;
            p.fechaActualizacion = actualizacion;
            return this;
        }

        /** Pregunta nueva: nace en Borrador, version 1. */
        public Pregunta build() {
            Instant ahora = Instant.now();
            p.clasificacion = new Clasificacion(competencia, tema, subtema, dificultad);
            p.estado = CodigoEstado.BORRADOR;
            p.version = VERSION_INICIAL;
            p.versionAnteriorId = null;
            p.fechaCreacion = ahora;
            p.fechaActualizacion = ahora;
            return p;
        }

        /** Pregunta existente tal como se guardo (estado, version y fechas incluidas). */
        public Pregunta reconstituir() {
            if (p.id == null || p.estado == null) {
                throw new IllegalStateException("Para reconstituir se requieren id y estado.");
            }
            p.clasificacion = new Clasificacion(competencia, tema, subtema, dificultad);
            if (p.version < VERSION_INICIAL) {
                p.version = VERSION_INICIAL;
            }
            return p;
        }
    }
}
