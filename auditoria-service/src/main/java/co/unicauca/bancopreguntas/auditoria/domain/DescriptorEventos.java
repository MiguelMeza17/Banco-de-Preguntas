package co.unicauca.bancopreguntas.auditoria.domain;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.function.Function;

/**
 * Traduce un evento del bus (su nombre logico y su JSON) a un {@link RegistroAuditoria}. Cada tipo
 * de evento sabe donde vienen la pregunta, el usuario y como describirse; un evento desconocido
 * igual se registra con una descripcion generica, para que la traza nunca pierda informacion.
 */
public class DescriptorEventos {

    private record Regla(String contexto, String campoUsuario, Function<JsonNode, String> descripcion) {
    }

    private static final Map<String, Regla> REGLAS = Map.of(
            "PreguntaCreada", new Regla("AUTORIA", "autorId",
                    e -> "Se creo la pregunta \"" + texto(e, "titulo") + "\" en Borrador."),
            "PreguntaEditada", new Regla("AUTORIA", "usuarioId",
                    e -> "Se edito el contenido de la pregunta \"" + texto(e, "titulo") + "\"."),
            "PreguntaEnviadaARevision", new Regla("AUTORIA", "autorId",
                    e -> "El autor envio a revision la pregunta \"" + texto(e, "titulo") + "\"."),
            "PreguntaCambioDeEstado", new Regla("AUTORIA", "usuarioId",
                    e -> "La pregunta paso de " + texto(e, "estadoAnterior") + " a " + texto(e, "estadoNuevo") + "."),
            "PreguntaVersionada", new Regla("AUTORIA", "autorId",
                    e -> "Se creo la version " + texto(e, "version") + " a partir de la pregunta "
                            + texto(e, "versionAnteriorId") + "."),
            "RevisoresAsignados", new Regla("REVISION", null,
                    e -> "Se asignaron los revisores " + e.path("revisorIds") + "."),
            "PreguntaEvaluada", new Regla("REVISION", "revisorId",
                    e -> "El revisor " + texto(e, "revisorId") + " dictamino " + texto(e, "resultado")
                            + (e.path("revisionCompleta").asBoolean()
                            ? ". Revision completa: " + texto(e, "resultadoPregunta") + "." : ". Faltan revisores.")));

    public RegistroAuditoria describir(String tipo, JsonNode evento) {
        Regla regla = REGLAS.get(tipo);
        String descripcion = regla == null ? "Evento " + tipo + " recibido." : regla.descripcion().apply(evento);
        Long usuario = regla == null || regla.campoUsuario() == null ? null : numero(evento, regla.campoUsuario());
        return new RegistroAuditoria(tipo, regla == null ? null : regla.contexto(), numero(evento, "preguntaId"),
                usuario, descripcion, evento.toString(), instante(evento));
    }

    public boolean conoce(String tipo) {
        return REGLAS.containsKey(tipo);
    }

    private static String texto(JsonNode e, String campo) {
        JsonNode v = e.path(campo);
        return v.isMissingNode() || v.isNull() ? "?" : v.asText();
    }

    private static Long numero(JsonNode e, String campo) {
        JsonNode v = e.path(campo);
        return v.canConvertToLong() ? v.asLong() : null;
    }

    private static Instant instante(JsonNode e) {
        JsonNode v = e.path("ocurridoEn");
        if (v.isNumber()) {
            double segundos = v.asDouble();
            return Instant.ofEpochSecond((long) segundos, (long) ((segundos % 1) * 1_000_000_000L));
        }
        if (v.isTextual()) {
            try {
                return Instant.parse(v.asText());
            } catch (DateTimeParseException ex) {
                return null;
            }
        }
        return null;
    }
}
