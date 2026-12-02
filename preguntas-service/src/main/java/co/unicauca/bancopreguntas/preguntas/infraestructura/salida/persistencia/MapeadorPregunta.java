package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Opciones;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;

/** Traduce entre el agregado del dominio y su entidad JPA, en los dos sentidos. */
final class MapeadorPregunta {

    private MapeadorPregunta() {
    }

    static PreguntaEntidad aEntidad(Pregunta p) {
        PreguntaEntidad e = new PreguntaEntidad();
        e.id = p.getId();
        e.tipo = p.getTipo();
        e.titulo = p.getTitulo();
        e.contexto = p.getContexto();
        e.enunciado = p.getEnunciado();
        e.opcionA = p.getOpciones().opcionA();
        e.opcionB = p.getOpciones().opcionB();
        e.opcionC = p.getOpciones().opcionC();
        e.opcionD = p.getOpciones().opcionD();
        e.respuestaCorrecta = p.getRespuestaCorrecta();
        e.justificacion = p.getJustificacion();
        e.bibliografia = p.getBibliografia();
        e.competencia = p.getCompetencia();
        e.tema = p.getTema();
        e.subtema = p.getSubtema();
        e.dificultad = p.getDificultad();
        e.estado = p.getEstado();
        e.autorId = p.getAutorId();
        e.version = p.getVersion();
        e.versionAnteriorId = p.getVersionAnteriorId();
        e.fechaCreacion = p.getFechaCreacion();
        e.fechaActualizacion = p.getFechaActualizacion();
        return e;
    }

    static Pregunta aDominio(PreguntaEntidad e) {
        return new Pregunta.Builder()
                .id(e.id)
                .tipo(e.tipo)
                .titulo(e.titulo)
                .contexto(e.contexto)
                .enunciado(e.enunciado)
                .opciones(new Opciones(e.opcionA, e.opcionB, e.opcionC, e.opcionD))
                .respuestaCorrecta(e.respuestaCorrecta)
                .justificacion(e.justificacion)
                .bibliografia(e.bibliografia)
                .competencia(e.competencia)
                .tema(e.tema)
                .subtema(e.subtema)
                .dificultad(e.dificultad)
                .autorId(e.autorId)
                .estado(e.estado)
                .version(e.version == null ? Pregunta.VERSION_INICIAL : e.version, e.versionAnteriorId)
                .fechas(e.fechaCreacion, e.fechaActualizacion)
                .reconstituir();
    }
}
