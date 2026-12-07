package br.com.hospital.service;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.PrioridadeEmergencia;
import br.com.hospital.model.ProfissionalSaude;
import br.com.hospital.model.SituacaoEmergencia;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;

@Service
public class AtendimentoEmergenciaService {

    private final AtendimentoEmergenciaRepository emergencias;
    private final PacienteService pacientes;
    private final ProfissionalSaudeService profissionais;
    private final DisponibilidadeService disponibilidade;

    public AtendimentoEmergenciaService(AtendimentoEmergenciaRepository emergencias,
            PacienteService pacientes,
            ProfissionalSaudeService profissionais,
            DisponibilidadeService disponibilidade) {
        this.emergencias = emergencias;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public AtendimentoEmergencia registrar(Long pacienteId, Long responsavelId, PrioridadeEmergencia prioridade) {
        Paciente paciente = pacientes.buscarPorId(pacienteId);
        ProfissionalSaude responsavel = profissionais.buscarPorId(responsavelId);
        return emergencias.save(new AtendimentoEmergencia(null, paciente, prioridade, responsavel));
    }

    @Transactional(readOnly = true)
    public AtendimentoEmergencia buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return emergencias.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<AtendimentoEmergencia> listar() {
        return List.copyOf(emergencias.findAll());
    }

    /** Ordem decrescente de gravidade; empates conservam a ordem de registro. */
    @Transactional(readOnly = true)
    public List<AtendimentoEmergencia> listarAguardandoAvaliacao() {
        return emergencias.findBySituacao(SituacaoEmergencia.AGUARDANDO_AVALIACAO).stream()
                .sorted(Comparator.comparing(AtendimentoEmergencia::getPrioridade).reversed()
                        .thenComparing(AtendimentoEmergencia::getId))
                .toList();
    }

    @Transactional
    public AtendimentoEmergencia iniciar(Long id) {
        AtendimentoEmergencia emergencia = buscarPorId(id);
        disponibilidade.exigirSemAtendimentoEmAndamento(emergencia.getResponsavel());
        emergencia.iniciar();
        return emergencias.save(emergencia);
    }

    @Transactional
    public AtendimentoEmergencia concluir(Long id) {
        AtendimentoEmergencia emergencia = buscarPorId(id);
        emergencia.concluir();
        return emergencias.save(emergencia);
    }
}
