package co.unicauca.bancopreguntas.preguntas.infraestructura.salida.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/** Spring Data sobre la entidad; solo lo usa el adaptador {@link RepositorioPreguntasJpa}. */
public interface PreguntaJpaRepository extends JpaRepository<PreguntaEntidad, Long>,
        JpaSpecificationExecutor<PreguntaEntidad> {

    Optional<PreguntaEntidad> findFirstByVersionAnteriorId(Long versionAnteriorId);
}
