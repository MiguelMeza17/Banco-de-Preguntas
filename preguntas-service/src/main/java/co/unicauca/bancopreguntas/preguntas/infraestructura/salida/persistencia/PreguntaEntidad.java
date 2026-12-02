package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Dificultad;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.TipoPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Modelo de persistencia (adaptador de salida). Es distinto del agregado {@code Pregunta}: aqui
 * viven las anotaciones JPA y la forma de las tablas, y {@link MapeadorPregunta} traduce entre los
 * dos. Asi el dominio no depende del ORM.
 */
@Entity
@Table(name = "preguntas", indexes = {
        @Index(name = "ix_preguntas_autor", columnList = "autor_id"),
        @Index(name = "ix_preguntas_estado", columnList = "estado"),
        @Index(name = "ix_preguntas_version_anterior", columnList = "version_anterior_id")})
public class PreguntaEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    TipoPregunta tipo;

    @Column(nullable = false, length = 150)
    String titulo;

    @Column(nullable = false, length = 4000)
    String contexto;

    @Column(nullable = false, length = 1000)
    String enunciado;

    @Column(name = "opcion_a", nullable = false, length = 500)
    String opcionA;

    @Column(name = "opcion_b", nullable = false, length = 500)
    String opcionB;

    @Column(name = "opcion_c", nullable = false, length = 500)
    String opcionC;

    @Column(name = "opcion_d", nullable = false, length = 500)
    String opcionD;

    @Column(name = "respuesta_correcta", nullable = false, length = 1)
    String respuestaCorrecta;

    @Column(nullable = false, length = 2000)
    String justificacion;

    @Column(nullable = false, length = 1000)
    String bibliografia;

    @Column(nullable = false, length = 100)
    String competencia;

    @Column(nullable = false, length = 100)
    String tema;

    @Column(nullable = false, length = 100)
    String subtema;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    Dificultad dificultad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    CodigoEstado estado;

    @Column(name = "autor_id", nullable = false)
    Long autorId;

    /** Nulo en filas del corte 2: se interpreta como version 1. */
    @Column(name = "version")
    Integer version;

    @Column(name = "version_anterior_id")
    Long versionAnteriorId;

    @Column(name = "fecha_creacion", nullable = false)
    Instant fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    Instant fechaActualizacion;

    protected PreguntaEntidad() {
        // requerido por JPA
    }

    public Long getId() {
        return id;
    }
}
