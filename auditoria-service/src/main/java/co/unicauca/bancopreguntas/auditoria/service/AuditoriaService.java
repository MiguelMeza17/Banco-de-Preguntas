package co.unicauca.bancopreguntas.auditoria.service;

import co.unicauca.bancopreguntas.auditoria.domain.DescriptorEventos;
import co.unicauca.bancopreguntas.auditoria.domain.RegistroAuditoria;
import co.unicauca.bancopreguntas.auditoria.repository.RegistroAuditoriaRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Casos de uso del contexto de Auditoria: registrar eventos y consultar la trazabilidad. */
@Service
public class AuditoriaService {

    public static final int TAMANO_MAXIMO_PAGINA = 100;

    private final RegistroAuditoriaRepository repositorio;
    private final DescriptorEventos descriptor = new DescriptorEventos();

    public AuditoriaService(RegistroAuditoriaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional
    public RegistroAuditoria registrar(String tipo, JsonNode evento) {
        return repositorio.save(descriptor.describir(tipo, evento));
    }

    /** RF-29 y RF-30: todo lo que le paso a una pregunta, en orden cronologico. */
    @Transactional(readOnly = true)
    public List<RegistroAuditoria> trazaDePregunta(Long preguntaId) {
        return repositorio.findByPreguntaIdOrderByOcurridoEnAscIdAsc(preguntaId);
    }

    @Transactional(readOnly = true)
    public Page<RegistroAuditoria> buscar(Long preguntaId, Long usuarioId, String tipo, int pagina, int tamano) {
        int tamanoValido = Math.min(Math.max(tamano, 1), TAMANO_MAXIMO_PAGINA);
        return repositorio.buscar(preguntaId, usuarioId, tipo == null || tipo.isBlank() ? null : tipo.strip(),
                PageRequest.of(Math.max(pagina, 0), tamanoValido));
    }
}
