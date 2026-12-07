package br.com.hospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.ProfissionalIncompativelException;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;

@Service
public class ProcedimentoCirurgicoService {

    private final ProcedimentoCirurgicoRepository procedimentos;
    private final PacienteService pacientes;
    private final ProfissionalSaudeService profissionais;
    private final DisponibilidadeService disponibilidade;

    public ProcedimentoCirurgicoService(ProcedimentoCirurgicoRepository procedimentos,
            PacienteService pacientes,
            ProfissionalSaudeService profissionais,
            DisponibilidadeService disponibilidade) {
        this.procedimentos = procedimentos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public ProcedimentoCirurgico agendar(Long pacienteId, Long cirurgiaoId, String descricao,
            String tipoCirurgia, LocalDateTime horario) {
        Paciente paciente = pacientes.buscarPorId(pacienteId);
        if (!(profissionais.buscarPorId(cirurgiaoId) instanceof Cirurgiao cirurgiao)) {
            throw new ProfissionalIncompativelException(
                    "O procedimento exige um cirurgião habilitado como responsável.");
        }
        disponibilidade.exigirDisponibilidade(cirurgiao, horario, null);
        disponibilidade.exigirPacienteDisponivel(paciente, horario, null);
        return procedimentos.save(
                new ProcedimentoCirurgico(null, paciente, cirurgiao, descricao, tipoCirurgia, horario));
    }

    @Transactional(readOnly = true)
    public ProcedimentoCirurgico buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return procedimentos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<ProcedimentoCirurgico> listar() {
        return List.copyOf(procedimentos.findAll());
    }

    @Transactional
    public ProcedimentoCirurgico iniciar(Long id, LocalDateTime inicio) {
        ProcedimentoCirurgico procedimento = buscarPorId(id);
        disponibilidade.exigirSemAtendimentoEmAndamento(procedimento.getCirurgiao());
        disponibilidade.exigirDisponibilidade(procedimento.getCirurgiao(), inicio, procedimento.getId());
        procedimento.iniciar(inicio);
        return procedimentos.save(procedimento);
    }

    @Transactional
    public ProcedimentoCirurgico concluir(Long id, LocalDateTime fim) {
        ProcedimentoCirurgico procedimento = buscarPorId(id);
        procedimento.concluir(fim);
        return procedimentos.save(procedimento);
    }

    @Transactional
    public void cancelar(Long id) {
        ProcedimentoCirurgico procedimento = buscarPorId(id);
        procedimento.cancelar();
        procedimentos.save(procedimento);
    }

    @Transactional
    public void registrarObservacoesPre(Long id, String observacoes) {
        ProcedimentoCirurgico procedimento = buscarPorId(id);
        procedimento.registrarObservacoesPre(observacoes);
        procedimentos.save(procedimento);
    }

    @Transactional
    public void registrarObservacoesPos(Long id, String observacoes) {
        ProcedimentoCirurgico procedimento = buscarPorId(id);
        procedimento.registrarObservacoesPos(observacoes);
        procedimentos.save(procedimento);
    }
}
