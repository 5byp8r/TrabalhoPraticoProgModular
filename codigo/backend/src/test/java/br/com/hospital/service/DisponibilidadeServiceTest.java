package br.com.hospital.service;

import static br.com.hospital.service.ServiceFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.com.hospital.model.AtendimentoIndisponivelException;
import br.com.hospital.model.MedicoClinicoGeral;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.SituacaoConsulta;
import br.com.hospital.model.SituacaoEmergencia;
import br.com.hospital.model.SituacaoProcedimento;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Disponibilidade do profissional e atendimentos simultâneos.
 * Os repositórios são mocks: nenhuma consulta chega ao PostgreSQL.
 */
@ExtendWith(MockitoExtension.class)
class DisponibilidadeServiceTest {

    @Mock ConsultaRepository consultas;
    @Mock ProcedimentoCirurgicoRepository procedimentos;
    @Mock AtendimentoEmergenciaRepository emergencias;

    DisponibilidadeService service;
    MedicoClinicoGeral medico = clinico(10L);
    Paciente paciente = paciente(1L);

    @BeforeEach
    void criarService() {
        service = new DisponibilidadeService(consultas, procedimentos, emergencias);
    }

    // ----- Disponibilidade do profissional -----

    @Test
    void profissionalSemAtendimentoNoHorarioEstaDisponivel() {
        when(consultas.existeConflitoHorario(eq(10L), any(), any(), isNull())).thenReturn(false);
        when(procedimentos.existeConflitoHorario(eq(10L), any(), isNull())).thenReturn(false);

        assertTrue(service.estaDisponivel(medico, HORARIO, null));
        assertDoesNotThrow(() -> service.exigirDisponibilidade(medico, HORARIO, null));
    }

    @Test
    void profissionalComConsultaNoHorarioLancaAtendimentoIndisponivelException() {
        when(consultas.existeConflitoHorario(10L, HORARIO.toLocalDate(), HORARIO.toLocalTime(), null))
                .thenReturn(true);

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> service.exigirDisponibilidade(medico, HORARIO, null));
        assertEquals("O profissional já possui um atendimento neste horário.", erro.getMessage());
    }

    @Test
    void profissionalComCirurgiaNoHorarioLancaAtendimentoIndisponivelException() {
        when(consultas.existeConflitoHorario(eq(10L), any(), any(), isNull())).thenReturn(false);
        when(procedimentos.existeConflitoHorario(eq(10L), any(), isNull())).thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.exigirDisponibilidade(medico, HORARIO, null));
    }

    @Test
    void reagendamentoIgnoraAPropriaConsultaNaVerificacao() {
        when(consultas.existeConflitoHorario(eq(10L), any(), any(), eq(99L))).thenReturn(false);
        when(procedimentos.existeConflitoHorario(eq(10L), any(), eq(99L))).thenReturn(false);

        assertDoesNotThrow(() -> service.exigirDisponibilidade(medico, HORARIO, 99L));
        verify(consultas).existeConflitoHorario(10L, HORARIO.toLocalDate(), HORARIO.toLocalTime(), 99L);
    }

    @Test
    void horarioNaoInformadoEhRejeitado() {
        assertThrows(IllegalArgumentException.class, () -> service.exigirDisponibilidade(medico, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.exigirPacienteDisponivel(paciente, null, null));
    }

    // ----- Atendimentos simultâneos do paciente -----

    @Test
    void pacienteSemAtendimentoNoHorarioPodeSerAgendado() {
        when(consultas.existeConflitoHorarioPaciente(eq(1L), any(), any(), isNull())).thenReturn(false);
        when(procedimentos.existeConflitoHorarioPaciente(eq(1L), any(), isNull())).thenReturn(false);

        assertTrue(service.pacienteDisponivel(paciente, HORARIO, null));
        assertDoesNotThrow(() -> service.exigirPacienteDisponivel(paciente, HORARIO, null));
    }

    @Test
    void pacienteComConsultaNoMesmoHorarioLancaAtendimentoIndisponivelException() {
        when(consultas.existeConflitoHorarioPaciente(1L, HORARIO.toLocalDate(), HORARIO.toLocalTime(), null))
                .thenReturn(true);

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> service.exigirPacienteDisponivel(paciente, HORARIO, null));
        assertEquals("O paciente já possui um atendimento neste horário.", erro.getMessage());
    }

    @Test
    void pacienteComCirurgiaNoMesmoHorarioLancaAtendimentoIndisponivelException() {
        when(consultas.existeConflitoHorarioPaciente(eq(1L), any(), any(), isNull())).thenReturn(false);
        when(procedimentos.existeConflitoHorarioPaciente(eq(1L), any(), isNull())).thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class,
                () -> service.exigirPacienteDisponivel(paciente, HORARIO, null));
    }

    // ----- Profissional já em atendimento -----

    @Test
    void profissionalLivrePodeIniciarAtendimento() {
        assertDoesNotThrow(() -> service.exigirSemAtendimentoEmAndamento(medico));
    }

    @Test
    void profissionalAtendendoEmergenciaNaoIniciaOutroAtendimento() {
        when(consultas.existsByMedicoIdAndSituacao(10L, SituacaoConsulta.EM_ATENDIMENTO)).thenReturn(false);
        when(procedimentos.existsByCirurgiaoIdAndSituacao(10L, SituacaoProcedimento.EM_ANDAMENTO)).thenReturn(false);
        when(emergencias.existsByResponsavelIdAndSituacao(10L, SituacaoEmergencia.EM_ATENDIMENTO)).thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class, () -> service.exigirSemAtendimentoEmAndamento(medico));
    }

    @Test
    void profissionalEmConsultaNaoIniciaOutroAtendimento() {
        when(consultas.existsByMedicoIdAndSituacao(10L, SituacaoConsulta.EM_ATENDIMENTO)).thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class, () -> service.exigirSemAtendimentoEmAndamento(medico));
    }
}
