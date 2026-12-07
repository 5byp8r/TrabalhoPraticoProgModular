package br.com.hospital.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.AtendimentoIndisponivelException;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProfissionalSaude;
import br.com.hospital.model.SituacaoConsulta;
import br.com.hospital.model.SituacaoEmergencia;
import br.com.hospital.model.SituacaoProcedimento;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Centraliza as regras de agenda e de atendimento simultaneo dos profissionais,
 * antes resolvidas em memoria por DadosHospitalares.
 */
@Service
public class DisponibilidadeService {

    private final ConsultaRepository consultas;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public DisponibilidadeService(ConsultaRepository consultas,
            ProcedimentoCirurgicoRepository procedimentos,
            AtendimentoEmergenciaRepository emergencias) {
        this.consultas = consultas;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    @Transactional(readOnly = true)
    public boolean estaDisponivel(ProfissionalSaude profissional, LocalDateTime horario, Long ignorarId) {
        if (horario == null) {
            throw new IllegalArgumentException("A data e o horário devem ser informados.");
        }
        Long profissionalId = profissional.getId();
        boolean consultaConflitante = consultas.existeConflitoHorario(
                profissionalId, horario.toLocalDate(), horario.toLocalTime(), ignorarId);
        boolean cirurgiaConflitante = procedimentos.existeConflitoHorario(
                profissionalId, paraOffset(horario), ignorarId);
        return !consultaConflitante && !cirurgiaConflitante;
    }

    @Transactional(readOnly = true)
    public void exigirDisponibilidade(ProfissionalSaude profissional, LocalDateTime horario, Long ignorarId) {
        if (!estaDisponivel(profissional, horario, ignorarId)) {
            throw new AtendimentoIndisponivelException("O profissional já possui um atendimento neste horário.");
        }
    }

    @Transactional(readOnly = true)
    public boolean pacienteDisponivel(Paciente paciente, LocalDateTime horario, Long ignorarId) {
        if (horario == null) {
            throw new IllegalArgumentException("A data e o horário devem ser informados.");
        }
        Long pacienteId = paciente.getId();
        boolean consultaConflitante = consultas.existeConflitoHorarioPaciente(
                pacienteId, horario.toLocalDate(), horario.toLocalTime(), ignorarId);
        boolean cirurgiaConflitante = procedimentos.existeConflitoHorarioPaciente(
                pacienteId, paraOffset(horario), ignorarId);
        return !consultaConflitante && !cirurgiaConflitante;
    }

    @Transactional(readOnly = true)
    public void exigirPacienteDisponivel(Paciente paciente, LocalDateTime horario, Long ignorarId) {
        if (!pacienteDisponivel(paciente, horario, ignorarId)) {
            throw new AtendimentoIndisponivelException("O paciente já possui um atendimento neste horário.");
        }
    }

    @Transactional(readOnly = true)
    public void exigirSemAtendimentoEmAndamento(ProfissionalSaude profissional) {
        Long id = profissional.getId();
        boolean ocupado = consultas.existsByMedicoIdAndSituacao(id, SituacaoConsulta.EM_ATENDIMENTO)
                || procedimentos.existsByCirurgiaoIdAndSituacao(id, SituacaoProcedimento.EM_ANDAMENTO)
                || emergencias.existsByResponsavelIdAndSituacao(id, SituacaoEmergencia.EM_ATENDIMENTO);
        if (ocupado) {
            throw new AtendimentoIndisponivelException("O profissional já está realizando um atendimento.");
        }
    }

    private static OffsetDateTime paraOffset(LocalDateTime valor) {
        return valor.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
