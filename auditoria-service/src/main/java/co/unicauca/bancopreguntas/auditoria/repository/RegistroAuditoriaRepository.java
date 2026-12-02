package co.unicauca.bancopreguntas.auditoria.repository;

import co.unicauca.bancopreguntas.auditoria.domain.RegistroAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {

    List<RegistroAuditoria> findByPreguntaIdOrderByOcurridoEnAscIdAsc(Long preguntaId);

    @Query("""
            select r from RegistroAuditoria r
            where (:preguntaId is null or r.preguntaId = :preguntaId)
              and (:usuarioId is null or r.usuarioId = :usuarioId)
              and (:tipo is null or r.tipoEvento = :tipo)
            order by r.ocurridoEn desc, r.id desc""")
    Page<RegistroAuditoria> buscar(@Param("preguntaId") Long preguntaId, @Param("usuarioId") Long usuarioId,
                                   @Param("tipo") String tipo, Pageable pagina);
}
