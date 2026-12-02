package co.unicauca.bancopreguntas.auditoria.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Entrada de la traza de auditoria (RF-29, RF-30, RNF-09): que paso, sobre que pregunta, quien lo
 * hizo y cuando. Es inmutable a proposito: una traza que se puede editar no sirve como evidencia,
 * asi que no tiene setters y el servicio solo inserta.
 */
@Entity
@Table(name = "registros_auditoria", indexes = {
        @Index(name = "ix_auditoria_pregunta", columnList = "pregunta_id"),
        @Index(name = "ix_auditoria_usuario", columnList = "usuario_id"),
        @Index(name = "ix_auditoria_tipo", columnList = "tipo_evento")})
public class RegistroAuditoria {

    public static final int MAX_DESCRIPCION = 1000;
    public static final int MAX_DATOS = 8000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_evento", nullable = false, length = 60)
    private String tipoEvento;

    @Column(name = "contexto_origen", nullable = false, length = 30)
    private String contextoOrigen;

    @Column(name = "pregunta_id")
    private Long preguntaId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @Column(nullable = false, length = MAX_DESCRIPCION)
    private String descripcion;

    @Column(length = MAX_DATOS)
    private String datos;

    @Column(name = "ocurrido_en", nullable = false)
    private Instant ocurridoEn;

    @Column(name = "registrado_en", nullable = false)
    private Instant registradoEn;

    protected RegistroAuditoria() {
        // requerido por JPA
    }

    /**
     * @param tipoEvento     nombre logico del evento (obligatorio)
     * @param contextoOrigen contexto que lo produjo: AUTORIA, REVISION, IDENTIDAD...
     * @param preguntaId     pregunta afectada (puede ser nula)
     * @param usuarioId      usuario responsable; nulo si fue una accion del sistema
     * @param descripcion    texto legible para el administrador (obligatorio)
     * @param datos          el evento original en JSON, para consultas posteriores
     * @param ocurridoEn     momento del hecho; si falta se usa el de registro
     */
    public RegistroAuditoria(String tipoEvento, String contextoOrigen, Long preguntaId, Long usuarioId,
                             String descripcion, String datos, Instant ocurridoEn) {
        if (tipoEvento == null || tipoEvento.isBlank()) {
            throw new IllegalArgumentException("El tipo de evento es obligatorio.");
        }
        if (descripcion == null || descripcion.isBlank()) {
            throw new IllegalArgumentException("La descripcion es obligatoria.");
        }
        this.tipoEvento = tipoEvento.strip();
        this.contextoOrigen = contextoOrigen == null || contextoOrigen.isBlank() ? "DESCONOCIDO" : contextoOrigen;
        this.preguntaId = preguntaId;
        this.usuarioId = usuarioId;
        this.descripcion = recortar(descripcion.strip(), MAX_DESCRIPCION);
        this.datos = datos == null ? null : recortar(datos, MAX_DATOS);
        this.registradoEn = Instant.now();
        this.ocurridoEn = ocurridoEn == null ? registradoEn : ocurridoEn;
    }

    private static String recortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo - 3) + "...";
    }

    public boolean esAccionDelSistema() {
        return usuarioId == null;
    }

    public Long getId() {
        return id;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public String getContextoOrigen() {
        return contextoOrigen;
    }

    public Long getPreguntaId() {
        return preguntaId;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getDatos() {
        return datos;
    }

    public Instant getOcurridoEn() {
        return ocurridoEn;
    }

    public Instant getRegistradoEn() {
        return registradoEn;
    }
}
