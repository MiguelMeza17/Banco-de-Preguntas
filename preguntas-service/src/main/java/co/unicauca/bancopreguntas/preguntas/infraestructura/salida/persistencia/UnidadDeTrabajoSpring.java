package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import co.unicauca.bancopreguntas.preguntas.dominio.puerto.UnidadDeTrabajo;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Implementa el puerto {@link UnidadDeTrabajo} con una transaccion de Spring sobre la base de datos. */
@Component
public class UnidadDeTrabajoSpring implements UnidadDeTrabajo {

    private final TransactionTemplate escritura;
    private final TransactionTemplate lectura;

    public UnidadDeTrabajoSpring(PlatformTransactionManager transacciones) {
        this.escritura = new TransactionTemplate(transacciones);
        this.lectura = new TransactionTemplate(transacciones);
        this.lectura.setReadOnly(true);
    }

    @Override
    public <T> T ejecutar(Supplier<T> operacion) {
        return escritura.execute(estado -> operacion.get());
    }

    @Override
    public <T> T consultar(Supplier<T> consulta) {
        return lectura.execute(estado -> consulta.get());
    }
}
