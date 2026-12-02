package co.unicauca.bancopreguntas.notificaciones.repository;

import co.unicauca.bancopreguntas.notificaciones.domain.RevisorAsignado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RevisorAsignadoRepository extends JpaRepository<RevisorAsignado, Long> {

    List<RevisorAsignado> findByPreguntaId(Long preguntaId);

    boolean existsByPreguntaIdAndRevisorId(Long preguntaId, Long revisorId);
}
