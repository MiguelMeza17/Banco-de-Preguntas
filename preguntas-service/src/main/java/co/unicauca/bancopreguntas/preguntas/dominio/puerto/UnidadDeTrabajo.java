package co.unicauca.bancopreguntas.preguntas.dominio.puerto;

import java.util.function.Supplier;

/**
 * Puerto de salida para delimitar transacciones sin que los casos de uso dependan de Spring.
 * Infraestructura lo implementa con una transaccion de base de datos; las pruebas, ejecutando la
 * operacion directamente.
 */
public interface UnidadDeTrabajo {

    <T> T ejecutar(Supplier<T> operacion);

    default void ejecutar(Runnable operacion) {
        ejecutar(() -> {
            operacion.run();
            return null;
        });
    }

    /** Operacion de solo lectura. */
    default <T> T consultar(Supplier<T> consulta) {
        return ejecutar(consulta);
    }
}
