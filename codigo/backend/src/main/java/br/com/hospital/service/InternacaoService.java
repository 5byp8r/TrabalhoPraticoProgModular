package br.com.hospital.service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.Paciente;
import br.com.hospital.model.ProfissionalSaude;
import br.com.hospital.model.Quarto;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.QuartoRepository;

@Service
public class InternacaoService {

    private final InternacaoRepository internacoes;
    private final QuartoRepository quartos;
    private final PacienteService pacientes;
    private final ProfissionalSaudeService profissionais;

    public InternacaoService(InternacaoRepository internacoes,
            QuartoRepository quartos,
            PacienteService pacientes,
            ProfissionalSaudeService profissionais) {
        this.internacoes = internacoes;
        this.quartos = quartos;
        this.pacientes = pacientes;
        this.profissionais = profissionais;
    }

    @Transactional
    public Internacao internar(Long pacienteId, Long responsavelId, Long quartoId,
            LocalDate entrada, LocalDate previsaoAlta, String observacoes) {
        Paciente paciente = pacientes.buscarPorId(pacienteId);
        ProfissionalSaude responsavel = profissionais.buscarPorId(responsavelId);
        Quarto quarto = buscarQuarto(quartoId);

        if (internacoes.existsByPacienteIdAndDataAltaIsNull(pacienteId)) {
            throw new IllegalStateException("O paciente já possui uma internação ativa.");
        }

        Internacao internacao = new Internacao(null, paciente, responsavel, quarto,
                entrada, previsaoAlta, observacoes);
        // Ocupa a vaga do quarto (valida capacidade e manutenção).
        quarto.admitir(internacao);
        quartos.save(quarto);
        return internacoes.save(internacao);
    }

    @Transactional(readOnly = true)
    public Internacao buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return internacoes.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<Internacao> listar() {
        return List.copyOf(internacoes.findAll());
    }

    @Transactional(readOnly = true)
    public List<Internacao> listarAtivas() {
        return List.copyOf(internacoes.findByDataAltaIsNull());
    }

    @Transactional
    public Internacao darAlta(Long id, LocalDate dataAlta) {
        Internacao internacao = buscarPorId(id);
        internacao.darAlta(dataAlta);
        quartos.save(internacao.getQuarto());
        return internacoes.save(internacao);
    }

    @Transactional
    public void registrarObservacoes(Long id, String observacoes) {
        Internacao internacao = buscarPorId(id);
        internacao.registrarObservacoes(observacoes);
        internacoes.save(internacao);
    }

    private Quarto buscarQuarto(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return quartos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }
}
