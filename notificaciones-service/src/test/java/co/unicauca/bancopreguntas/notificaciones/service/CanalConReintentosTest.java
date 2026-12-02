package co.unicauca.bancopreguntas.notificaciones.service;

import co.unicauca.bancopreguntas.notificaciones.domain.Notificacion;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Patron Decorator: reintentos sobre cualquier canal sin modificarlo. */
class CanalConReintentosTest {

    private final Notificacion aviso = Notificacion.paraUsuario(3L, "Prueba", 1L, "Titulo", "Mensaje");

    @Test
    void siElCanalFuncionaSeEnviaUnaSolaVez() {
        AtomicInteger llamadas = new AtomicInteger();
        new CanalConReintentos(n -> llamadas.incrementAndGet(), 3).enviar(aviso);

        assertThat(llamadas).hasValue(1);
    }

    @Test
    void reintentaHastaQueElCanalResponde() {
        AtomicInteger llamadas = new AtomicInteger();
        CanalNotificacion inestable = n -> {
            if (llamadas.incrementAndGet() < 3) {
                throw new IllegalStateException("SMTP no disponible");
            }
        };

        new CanalConReintentos(inestable, 3).enviar(aviso);

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void siSiempreFallaNoPropagaElErrorPorqueElAvisoYaQuedoEnLaBandeja() {
        AtomicInteger llamadas = new AtomicInteger();
        CanalNotificacion caido = n -> {
            llamadas.incrementAndGet();
            throw new IllegalStateException("caido");
        };

        assertThatCode(() -> new CanalConReintentos(caido, 2).enviar(aviso)).doesNotThrowAnyException();
        assertThat(llamadas).hasValue(2);
    }

    @Test
    void exigeAlMenosUnIntento() {
        assertThatThrownBy(() -> new CanalConReintentos(new CanalCorreoSimulado(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void losDecoradoresSePuedenApilar() {
        AtomicInteger llamadas = new AtomicInteger();
        CanalNotificacion apilado = new CanalConReintentos(new CanalConReintentos(n -> llamadas.incrementAndGet(), 2), 2);

        apilado.enviar(aviso);

        assertThat(llamadas).hasValue(1);
    }
}
