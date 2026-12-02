package co.unicauca.bancopreguntas.preguntas;

import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.CreadorPreguntaSeleccionMultiple;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.Pregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.modelo.estado.CodigoEstado;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.adaptador.PreguntaRequestAdapter;
import co.unicauca.bancopreguntas.preguntas.infraestructura.entrada.rest.dto.PreguntaRequest;

/** Datos de prueba reutilizables. */
public final class PreguntasDePrueba {

    public static final Long AUTOR = 2L;

    private PreguntasDePrueba() {
    }

    public static PreguntaRequest valida() {
        return conTemaYCompetencia("Estadistica", "Razonamiento cuantitativo", "MEDIA", "Lectura de graficas");
    }

    public static PreguntaRequest conTemaYCompetencia(String tema, String competencia, String dificultad, String titulo) {
        return new PreguntaRequest(null, titulo,
                "La grafica muestra la produccion de cafe del Cauca entre 2018 y 2023.",
                "Segun la grafica, ¿en que ano se produjo el mayor crecimiento?",
                "2019", "2020", "2021", "2022", "c",
                "Entre 2020 y 2021 la produccion paso de 40 a 65 toneladas, el mayor aumento del periodo.",
                "DANE (2024). Encuesta nacional agropecuaria.",
                competencia, tema, "Interpretacion de graficas", dificultad);
    }

    public static Pregunta pregunta(PreguntaRequest request) {
        return new CreadorPreguntaSeleccionMultiple().crear(new PreguntaRequestAdapter(request), AUTOR);
    }

    public static Pregunta pregunta() {
        return pregunta(valida());
    }

    /** Pregunta como si viniera de la base de datos, con id y en el estado indicado. */
    public static Pregunta guardada(Long id, CodigoEstado estado) {
        Pregunta p = pregunta();
        return new Pregunta.Builder()
                .id(id).tipo(p.getTipo()).titulo(p.getTitulo()).contexto(p.getContexto())
                .enunciado(p.getEnunciado()).opciones(p.getOpciones()).respuestaCorrecta(p.getRespuestaCorrecta())
                .justificacion(p.getJustificacion()).bibliografia(p.getBibliografia())
                .competencia(p.getCompetencia()).tema(p.getTema()).subtema(p.getSubtema())
                .dificultad(p.getDificultad()).autorId(AUTOR).estado(estado)
                .version(1, null).fechas(p.getFechaCreacion(), p.getFechaActualizacion())
                .reconstituir();
    }
}
