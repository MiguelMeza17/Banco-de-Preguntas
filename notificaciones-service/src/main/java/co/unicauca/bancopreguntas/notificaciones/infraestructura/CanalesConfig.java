package co.unicauca.bancopreguntas.notificaciones.infraestructura;

import co.unicauca.bancopreguntas.notificaciones.service.CanalConReintentos;
import co.unicauca.bancopreguntas.notificaciones.service.CanalCorreoSimulado;
import co.unicauca.bancopreguntas.notificaciones.service.CanalNotificacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Arma el canal de envio: correo simulado decorado con reintentos (patron Decorator). */
@Configuration
public class CanalesConfig {

    @Bean
    public CanalNotificacion canalNotificacion(@Value("${notificaciones.reintentos:3}") int reintentos) {
        return new CanalConReintentos(new CanalCorreoSimulado(), reintentos);
    }
}
