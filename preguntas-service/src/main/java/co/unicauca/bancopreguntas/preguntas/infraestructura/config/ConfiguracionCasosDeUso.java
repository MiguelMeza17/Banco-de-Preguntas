package co.unicauca.bancopreguntas.preguntas.infraestructura.config;

import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CambiarEstadoPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.ConsultarPreguntasCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.CrearVersionMejoradaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.EditarPreguntaCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.puerto.entrada.RegistrarResultadoRevisionCasoUso;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CambiarEstadoPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.ConsultarPreguntasServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CrearPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.CrearVersionMejoradaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.EditarPreguntaServicio;
import co.unicauca.bancopreguntas.preguntas.aplicacion.servicio.RegistrarResultadoRevisionServicio;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.CreadorPregunta;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.CreadorPreguntaSeleccionMultiple;
import co.unicauca.bancopreguntas.preguntas.dominio.fabrica.FabricaPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.PublicadorEventos;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.RepositorioPreguntas;
import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Ensambla el hexagono: el dominio y la aplicacion son Java puro y no tienen anotaciones de Spring,
 * asi que aqui se crean sus objetos y se les inyectan los adaptadores de salida (repositorio JPA,
 * publicador JMS y unidad de trabajo transaccional).
 */
@Configuration
public class ConfiguracionCasosDeUso {

    @Bean
    public CreadorPregunta creadorSeleccionMultiple() {
        return new CreadorPreguntaSeleccionMultiple();
    }

    @Bean
    public FabricaPreguntas fabricaPreguntas(List<CreadorPregunta> creadores) {
        return new FabricaPreguntas(creadores);
    }

    @Bean
    public CrearPreguntaCasoUso crearPregunta(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                              PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        return new CrearPreguntaServicio(repositorio, fabrica, eventos, transaccion);
    }

    @Bean
    public EditarPreguntaCasoUso editarPregunta(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                                PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        return new EditarPreguntaServicio(repositorio, fabrica, eventos, transaccion);
    }

    @Bean
    public ConsultarPreguntasCasoUso consultarPreguntas(RepositorioPreguntas repositorio, UnidadDeTrabajo transaccion) {
        return new ConsultarPreguntasServicio(repositorio, transaccion);
    }

    @Bean
    public CambiarEstadoPreguntaCasoUso cambiarEstado(RepositorioPreguntas repositorio, PublicadorEventos eventos,
                                                      UnidadDeTrabajo transaccion) {
        return new CambiarEstadoPreguntaServicio(repositorio, eventos, transaccion);
    }

    @Bean
    public RegistrarResultadoRevisionCasoUso registrarResultadoRevision(RepositorioPreguntas repositorio,
                                                                        PublicadorEventos eventos,
                                                                        UnidadDeTrabajo transaccion) {
        return new RegistrarResultadoRevisionServicio(repositorio, eventos, transaccion);
    }

    @Bean
    public CrearVersionMejoradaCasoUso crearVersionMejorada(RepositorioPreguntas repositorio, FabricaPreguntas fabrica,
                                                            PublicadorEventos eventos, UnidadDeTrabajo transaccion) {
        return new CrearVersionMejoradaServicio(repositorio, fabrica, eventos, transaccion);
    }

    @Bean
    public OpenAPI apiPreguntas() {
        return new OpenAPI()
                .info(new Info()
                        .title("preguntas-service")
                        .version("0.3.0")
                        .description("Autoria de preguntas del banco Saber Pro: creacion, ciclo de vida, consulta y "
                                + "versiones mejoradas. Arquitectura hexagonal + DDD."))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
