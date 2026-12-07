package br.com.hospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.ConsultaEspecializada;
import br.com.hospital.model.ConsultaRotina;
import br.com.hospital.model.Especialidade;
import br.com.hospital.model.MedicoClinicoGeral;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProfissionalIncompativelException;
import br.com.hospital.model.ProfissionalSaude;
import br.com.hospital.model.SituacaoConsulta;
import br.com.hospital.repository.ConsultaRepository;

@Service
public class ConsultaService {

    private final ConsultaRepository consultas;
    private final PacienteService pacientes;
    private final ProfissionalSaudeService profissionais;
    private final DisponibilidadeService disponibilidade;

    public ConsultaService(ConsultaRepository consultas,
            PacienteService pacientes,
            ProfissionalSaudeService profissionais,
            DisponibilidadeService disponibilidade) {
        this.consultas = consultas;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public ConsultaRotina agendarRotina(Long pacienteId, Long medicoId, LocalDateTime horario, String motivo) {
        Paciente paciente = pacientes.buscarPorId(pacienteId);
        ProfissionalSaude medico = profissionais.buscarPorId(medicoId);
        disponibilidade.exigirDisponibilidade(medico, horario, null);
        disponibilidade.exigirPacienteDisponivel(paciente, horario, null);
        return consultas.save(new ConsultaRotina(null, paciente, medico, horario, motivo));
    }

    @Transactional
    public ConsultaEspecializada agendarEspecializada(Long pacienteId, Long medicoId,
            LocalDateTime horario, String motivo, Especialidade especialidade) {
        Paciente paciente = pacientes.buscarPorId(pacienteId);
        ProfissionalSaude medico = profissionais.buscarPorId(medicoId);
        disponibilidade.exigirDisponibilidade(medico, horario, null);
        disponibilidade.exigirPacienteDisponivel(paciente, horario, null);
        return consultas.save(
                new ConsultaEspecializada(null, paciente, medico, horario, motivo, especialidade));
    }

    @Transactional
    public ConsultaEspecializada encaminhar(Long clinicoId, Long pacienteId, Long especialistaId,
            LocalDateTime horario, String motivo) {
        if (!(profissionais.buscarPorId(clinicoId) instanceof MedicoClinicoGeral)) {
            throw new ProfissionalIncompativelException("O encaminhamento deve ser realizado por um clínico geral.");
        }
        if (!(profissionais.buscarPorId(especialistaId) instanceof MedicoEspecialista especialista)) {
            throw new ProfissionalIncompativelException("O profissional de destino deve ser especialista.");
        }
        return agendarEspecializada(pacienteId, especialistaId, horario, motivo, especialista.getEspecialidade());
    }

    @Transactional(readOnly = true)
    public Consulta buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return consultas.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro nao encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<Consulta> listar() {
        return List.copyOf(consultas.findAll());
    }

    @Transactional
    public Consulta reagendar(Long id, LocalDateTime horario) {
        Consulta consulta = buscarPorId(id);
        disponibilidade.exigirDisponibilidade(consulta.getMedico(), horario, consulta.getId());
        disponibilidade.exigirPacienteDisponivel(consulta.getPaciente(), horario, consulta.getId());
        consulta.agendarConsulta(horario);
        return consultas.save(consulta);
    }

    @Transactional
    public Consulta alterarSituacao(Long id, SituacaoConsulta situacao) {
        Consulta consulta = buscarPorId(id);
        if (situacao == SituacaoConsulta.EM_ATENDIMENTO) {
            disponibilidade.exigirDisponibilidade(consulta.getMedico(), consulta.getDataHora(), consulta.getId());
            disponibilidade.exigirSemAtendimentoEmAndamento(consulta.getMedico());
        }
        consulta.controlarConsulta(situacao);
        return consultas.save(consulta);
    }

    @Transactional
    public void registrarObservacoes(Long id, String observacoes) {
        Consulta consulta = buscarPorId(id);
        consulta.registrarObservacoes(observacoes);
        consultas.save(consulta);
    }
}
