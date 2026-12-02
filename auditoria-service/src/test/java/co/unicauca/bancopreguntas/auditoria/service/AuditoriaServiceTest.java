package co.unicauca.bancopreguntas.auditoria.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/** Traza contra una base H2 real. */
@DataJpaTest
@Import(AuditoriaService.class)
class AuditoriaServiceTest {

    @Autowired
    private AuditoriaService service;

    private final ObjectMapper json = new ObjectMapper();

    private void registrar(String tipo, String cuerpo) throws Exception {
        service.registrar(tipo, json.readTree(cuerpo));
    }

    @Test
    void laTrazaDeUnaPreguntaVaEnOrdenCronologico() throws Exception {
        registrar("PreguntaCreada", "{\"preguntaId\":1,\"autorId\":2,\"titulo\":\"T\",\"ocurridoEn\":\"2026-11-20T10:00:00Z\"}");
        registrar("PreguntaCambioDeEstado", "{\"preguntaId\":1,\"usuarioId\":2,\"estadoAnterior\":\"BORRADOR\","
                + "\"estadoNuevo\":\"PENDIENTE_REVISION\",\"ocurridoEn\":\"2026-11-20T11:00:00Z\"}");
        registrar("PreguntaCreada", "{\"preguntaId\":2,\"autorId\":2,\"titulo\":\"Otra\"}");

        assertThat(service.trazaDePregunta(1L)).extracting(r -> r.getTipoEvento())
                .containsExactly("PreguntaCreada", "PreguntaCambioDeEstado");
    }

    @Test
    void filtraPorUsuarioYTipoConPaginacion() throws Exception {
        for (int i = 1; i <= 5; i++) {
            registrar("PreguntaCreada", "{\"preguntaId\":" + i + ",\"autorId\":2,\"titulo\":\"T\"}");
        }
        registrar("PreguntaEvaluada", "{\"preguntaId\":1,\"revisorId\":3,\"resultado\":\"APROBADA\"}");

        assertThat(service.buscar(null, 2L, null, 0, 2).getTotalElements()).isEqualTo(5);
        assertThat(service.buscar(null, 2L, null, 0, 2).getContent()).hasSize(2);
        assertThat(service.buscar(null, null, "PreguntaEvaluada", 0, 10).getContent())
                .singleElement().satisfies(r -> assertThat(r.getUsuarioId()).isEqualTo(3L));
        assertThat(service.buscar(1L, null, " ", -1, 1000).getSize()).isEqualTo(AuditoriaService.TAMANO_MAXIMO_PAGINA);
    }
}
