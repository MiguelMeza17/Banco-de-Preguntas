package co.unicauca.bancopreguntas.notificaciones.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Proyeccion local construida con el evento RevisoresAsignados: que revisores evaluaron cada
 * pregunta. Sirve para avisarles cuando el autor saca una version mejorada (HU-6) sin consultar a
 * revision-service.
 */
@Entity
@Table(name = "revisores_por_pregunta", indexes = @Index(name = "ix_revisor_pregunta", columnList = "pregunta_id"))
public class RevisorAsignado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pregunta_id", nullable = false)
    private Long preguntaId;

    @Column(name = "revisor_id", nullable = false)
    private Long revisorId;

    protected RevisorAsignado() {
        // requerido por JPA
    }

    public RevisorAsignado(Long preguntaId, Long revisorId) {
        this.preguntaId = preguntaId;
        this.revisorId = revisorId;
    }

    public Long getPreguntaId() {
        return preguntaId;
    }

    public Long getRevisorId() {
        return revisorId;
    }
}
