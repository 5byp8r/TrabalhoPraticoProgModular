package br.com.hospital.service;

import static br.com.hospital.service.ServiceFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.com.hospital.model.AtendimentoIndisponivelException;
import br.com.hospital.model.ConsultaEspecializada;
import br.com.hospital.model.ConsultaRotina;
import br.com.hospital.model.Especialidade;
import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.ProfissionalIncompativelException;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;

/**
 * Agendamento de consultas e cirurgias: compatibilidade profissional × modalidade,
 * disponibilidade do profissional e atendimentos simultâneos.
 * Usa o DisponibilidadeService real com repositórios mockados (sem banco).
 */
@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    @Mock ConsultaRepository consultas;
    @Mock ProcedimentoCirurgicoRepository procedimentos;
    @Mock AtendimentoEmergenciaRepository emergencias;
    @Mock PacienteService pacientes;
    @Mock ProfissionalSaudeService profissionais;

    ConsultaService consultaService;
    ProcedimentoCirurgicoService procedimentoService;

    @BeforeEach
    void criarServices() {
        DisponibilidadeService disponibilidade = new DisponibilidadeService(consultas, procedimentos, emergencias);
        consultaService = new ConsultaService(consultas, pacientes, profissionais, disponibilidade);
        procedimentoService = new ProcedimentoCirurgicoService(procedimentos, pacientes, profissionais, disponibilidade);
        lenient().when(pacientes.buscarPorId(1L)).thenReturn(paciente(1L));
        lenient().when(consultas.save(any())).then(returnsFirstArg());
        lenient().when(procedimentos.save(any())).then(returnsFirstArg());
    }

    // ----- Compatibilidade entre profissional e modalidade -----

    @Test
    void consultaDeRotinaComClinicoGeralEhAgendada() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));

        ConsultaRotina consulta = consultaService.agendarRotina(1L, 10L, HORARIO, "Check-up");

        assertEquals(HORARIO, consulta.getDataHora());
        verify(consultas).save(consulta);
    }

    @Test
    void consultaDeRotinaComEspecialistaLancaProfissionalIncompativelException() {
        when(profissionais.buscarPorId(20L)).thenReturn(especialista(20L, Especialidade.CARDIOLOGIA));

        assertThrows(ProfissionalIncompativelException.class,
                () -> consultaService.agendarRotina(1L, 20L, HORARIO, "Check-up"));
        verify(consultas, never()).save(any());
    }

    @Test
    void consultaEspecializadaComEspecialistaDaAreaEhAgendada() {
        when(profissionais.buscarPorId(20L)).thenReturn(especialista(20L, Especialidade.CARDIOLOGIA));

        ConsultaEspecializada consulta = consultaService.agendarEspecializada(1L, 20L, HORARIO,
                "Dor no peito", Especialidade.CARDIOLOGIA);

        assertEquals(Especialidade.CARDIOLOGIA, consulta.getEspecialidade());
        verify(consultas).save(consulta);
    }

    @Test
    void consultaEspecializadaComEspecialidadeDiferenteLancaProfissionalIncompativelException() {
        when(profissionais.buscarPorId(20L)).thenReturn(especialista(20L, Especialidade.CARDIOLOGIA));

        assertThrows(ProfissionalIncompativelException.class, () -> consultaService.agendarEspecializada(
                1L, 20L, HORARIO, "Dor de cabeça", Especialidade.NEUROLOGIA));
        verify(consultas, never()).save(any());
    }

    @Test
    void consultaEspecializadaComClinicoGeralLancaProfissionalIncompativelException() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));

        assertThrows(ProfissionalIncompativelException.class, () -> consultaService.agendarEspecializada(
                1L, 10L, HORARIO, "Dor no peito", Especialidade.CARDIOLOGIA));
        verify(consultas, never()).save(any());
    }

    @Test
    void encaminhamentoExigeClinicoDeOrigemEEspecialistaDeDestino() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));
        when(profissionais.buscarPorId(20L)).thenReturn(especialista(20L, Especialidade.ORTOPEDIA));
        when(profissionais.buscarPorId(30L)).thenReturn(cirurgiao(30L));

        ConsultaEspecializada consulta = consultaService.encaminhar(10L, 1L, 20L, HORARIO, "Dor no joelho");
        assertEquals(Especialidade.ORTOPEDIA, consulta.getEspecialidade());

        assertThrows(ProfissionalIncompativelException.class,
                () -> consultaService.encaminhar(30L, 1L, 20L, HORARIO, "Dor no joelho"));
        assertThrows(ProfissionalIncompativelException.class,
                () -> consultaService.encaminhar(10L, 1L, 30L, HORARIO, "Dor no joelho"));
    }

    @Test
    void procedimentoComCirurgiaoEhAgendado() {
        when(profissionais.buscarPorId(30L)).thenReturn(cirurgiao(30L));

        ProcedimentoCirurgico procedimento = procedimentoService.agendar(1L, 30L, "Apendicectomia",
                "Abdominal", HORARIO);

        assertEquals(30L, procedimento.getCirurgiao().getId());
        verify(procedimentos).save(procedimento);
    }

    @Test
    void procedimentoSemCirurgiaoLancaProfissionalIncompativelException() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));

        assertThrows(ProfissionalIncompativelException.class, () -> procedimentoService.agendar(
                1L, 10L, "Apendicectomia", "Abdominal", HORARIO));
        verify(procedimentos, never()).save(any());
    }

    // ----- Disponibilidade do profissional -----

    @Test
    void profissionalOcupadoNoHorarioImpedeAgendamento() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));
        when(consultas.existeConflitoHorario(10L, HORARIO.toLocalDate(), HORARIO.toLocalTime(), null))
                .thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendarRotina(1L, 10L, HORARIO, "Check-up"));
        verify(consultas, never()).save(any());
    }

    @Test
    void cirurgiaoOcupadoNoHorarioImpedeAgendamentoDeProcedimento() {
        when(profissionais.buscarPorId(30L)).thenReturn(cirurgiao(30L));
        when(procedimentos.existeConflitoHorario(any(), any(), any())).thenReturn(true);

        assertThrows(AtendimentoIndisponivelException.class, () -> procedimentoService.agendar(
                1L, 30L, "Apendicectomia", "Abdominal", HORARIO));
        verify(procedimentos, never()).save(any());
    }

    // ----- Atendimentos simultâneos -----

    @Test
    void pacienteComAtendimentoNoMesmoHorarioNaoPodeSerAgendado() {
        when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));
        when(consultas.existeConflitoHorarioPaciente(1L, HORARIO.toLocalDate(), HORARIO.toLocalTime(), null))
                .thenReturn(true);

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendarRotina(1L, 10L, HORARIO, "Check-up"));
        assertEquals("O paciente já possui um atendimento neste horário.", erro.getMessage());
        verify(consultas, never()).save(any());
    }

    @Test
    void mesmoPacienteEmHorariosDiferentesPodeSerAgendado() {
        when(profissionais.buscarPorId(anyLong())).thenReturn(clinico(10L));

        consultaService.agendarRotina(1L, 10L, HORARIO, "Check-up");
        consultaService.agendarRotina(1L, 10L, HORARIO.plusHours(1), "Retorno");

        verify(consultas, org.mockito.Mockito.times(2)).save(any());
    }
}
