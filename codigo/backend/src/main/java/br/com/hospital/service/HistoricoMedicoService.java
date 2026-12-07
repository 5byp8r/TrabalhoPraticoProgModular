package br.com.hospital.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.model.Consulta;
import br.com.hospital.model.Internacao;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;
import br.com.hospital.model.ProcedimentoCirurgico;

@Service
public class HistoricoMedicoService {

    private final PacienteService pacientes;
    private final ConsultaRepository consultas;
    private final InternacaoRepository internacoes;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public HistoricoMedicoService(PacienteService pacientes,
            ConsultaRepository consultas,
            InternacaoRepository internacoes,
            ProcedimentoCirurgicoRepository procedimentos,
            AtendimentoEmergenciaRepository emergencias) {
        this.pacientes = pacientes;
        this.consultas = consultas;
        this.internacoes = internacoes;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
    }

    /** Inclui todos os registros, inclusive cancelados, para conservar o histórico. */
    @Transactional(readOnly = true)
    public HistoricoMedico consultar(Long pacienteId) {
        // Garante que o paciente existe antes de montar o histórico.
        Long id = pacientes.buscarPorId(pacienteId).getId();
        return new HistoricoMedico(
                consultas.findByPacienteId(id),
                internacoes.findByPacienteId(id),
                procedimentos.findByPacienteId(id),
                emergencias.findByPacienteId(id));
    }

    public record HistoricoMedico(List<Consulta> consultas, List<Internacao> internacoes,
            List<ProcedimentoCirurgico> procedimentos, List<AtendimentoEmergencia> emergencias) {
        public HistoricoMedico {
            consultas = List.copyOf(consultas);
            internacoes = List.copyOf(internacoes);
            procedimentos = List.copyOf(procedimentos);
            emergencias = List.copyOf(emergencias);
        }
    }
}
