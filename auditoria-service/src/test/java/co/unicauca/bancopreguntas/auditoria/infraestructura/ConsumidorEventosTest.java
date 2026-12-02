package co.unicauca.bancopreguntas.auditoria.infraestructura;

import co.unicauca.bancopreguntas.auditoria.service.AuditoriaService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsumidorEventosTest {

    private final AuditoriaService service = mock(AuditoriaService.class);
    private final ConsumidorEventos consumidor = new ConsumidorEventos(service, new ObjectMapper());

    @Test
    void leeElTipoDeLaCabeceraYElJsonDelCuerpo() throws Exception {
        TextMessage m = mock(TextMessage.class);
        when(m.getStringProperty("_tipo")).thenReturn("PreguntaCreada");
        when(m.getText()).thenReturn("{\"preguntaId\":4,\"autorId\":2}");

        consumidor.preguntaCreada(m);

        ArgumentCaptor<JsonNode> evento = ArgumentCaptor.forClass(JsonNode.class);
        verify(service).registrar(eq("PreguntaCreada"), evento.capture());
        assertThat(evento.getValue().path("preguntaId").asLong()).isEqualTo(4L);
    }

    @Test
    void ignoraMensajesSinTipoOConJsonInvalido() throws Exception {
        TextMessage sinTipo = mock(TextMessage.class);
        when(sinTipo.getText()).thenReturn("{}");
        consumidor.preguntaEvaluada(sinTipo);

        TextMessage roto = mock(TextMessage.class);
        when(roto.getStringProperty("_tipo")).thenReturn("PreguntaCreada");
        when(roto.getText()).thenReturn("{no es json");
        consumidor.cambioDeEstado(roto);

        consumidor.revisoresAsignados(mock(Message.class));

        verify(service, never()).registrar(any(), any());
    }
}
