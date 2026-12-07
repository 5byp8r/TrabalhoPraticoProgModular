package br.com.hospital.service;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Paciente;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.PacienteRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;

@Service
public class PacienteService {

    private final PacienteRepository pacientes;
    private final ConsultaRepository consultas;
    private final InternacaoRepository internacoes;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;

    public PacienteService(PacienteRepository pacientes,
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

    @Transactional
    public Paciente cadastrar(String nome, String cpf, LocalDate nascimento,
            String telefone, String endereco, String email) {
        validarDados(nome, telefone, endereco, email);
        String documento = Validacoes.exigirTexto(cpf, "o CPF").replaceAll("[.\\-\\s]", "");
        if (!documento.matches("[0-9]{11}")) {
            throw new IllegalArgumentException("O CPF deve conter 11 dígitos.");
        }
        if (nascimento == null || nascimento.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Informe uma data de nascimento válida.");
        }
        if (pacientes.existsByCpf(documento)) {
            throw new IllegalStateException("Já existe um paciente com este CPF.");
        }
        return pacientes.save(new Paciente(null, nome.trim(), documento,
                nascimento, telefone.trim(), endereco.trim(), email.trim()));
    }

    @Transactional(readOnly = true)
    public Paciente buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return pacientes.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<Paciente> listar() {
        return List.copyOf(pacientes.findAll());
    }

    @Transactional
    public Paciente atualizar(Long id, String nome, String telefone, String endereco, String email) {
        Paciente paciente = buscarPorId(id);
        validarDados(nome, telefone, endereco, email);
        paciente.editarDados(nome, telefone.trim(), endereco.trim(), email.trim());
        return pacientes.save(paciente);
    }

    @Transactional
    public void excluir(Long id) {
        Paciente paciente = buscarPorId(id);
        if (consultas.existsByPacienteId(id) || internacoes.existsByPacienteId(id)
                || procedimentos.existsByPacienteId(id) || emergencias.existsByPacienteId(id)) {
            throw new IllegalStateException("O paciente possui histórico de atendimentos e não pode ser excluído.");
        }
        pacientes.delete(paciente);
    }

    private void validarDados(String nome, String telefone, String endereco, String email) {
        Validacoes.exigirTexto(nome, "o nome");
        Validacoes.exigirTexto(telefone, "o telefone");
        Validacoes.exigirTexto(endereco, "o endereço");
        Validacoes.exigirTexto(email, "o e-mail");
    }
}
