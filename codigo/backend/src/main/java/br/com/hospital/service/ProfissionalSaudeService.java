package br.com.hospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.Especialidade;
import br.com.hospital.model.MedicoClinicoGeral;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.ProfissionalSaude;
import br.com.hospital.repository.AtendimentoEmergenciaRepository;
import br.com.hospital.repository.ConsultaRepository;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.ProcedimentoCirurgicoRepository;
import br.com.hospital.repository.ProfissionalSaudeRepository;

@Service
public class ProfissionalSaudeService {

    private final ProfissionalSaudeRepository profissionais;
    private final ConsultaRepository consultas;
    private final InternacaoRepository internacoes;
    private final ProcedimentoCirurgicoRepository procedimentos;
    private final AtendimentoEmergenciaRepository emergencias;
    private final DisponibilidadeService disponibilidade;

    public ProfissionalSaudeService(ProfissionalSaudeRepository profissionais,
            ConsultaRepository consultas,
            InternacaoRepository internacoes,
            ProcedimentoCirurgicoRepository procedimentos,
            AtendimentoEmergenciaRepository emergencias,
            DisponibilidadeService disponibilidade) {
        this.profissionais = profissionais;
        this.consultas = consultas;
        this.internacoes = internacoes;
        this.procedimentos = procedimentos;
        this.emergencias = emergencias;
        this.disponibilidade = disponibilidade;
    }

    @Transactional
    public MedicoClinicoGeral cadastrarClinicoGeral(String nome, String registro, String telefone, String email) {
        validarCadastro(nome, registro, telefone, email);
        return profissionais.save(
                new MedicoClinicoGeral(null, nome.trim(), registro.trim(), telefone.trim(), email.trim()));
    }

    @Transactional
    public MedicoEspecialista cadastrarEspecialista(String nome, String registro, String telefone,
            String email, Especialidade especialidade) {
        validarCadastro(nome, registro, telefone, email);
        return profissionais.save(new MedicoEspecialista(
                null, nome.trim(), registro.trim(), telefone.trim(), email.trim(), especialidade));
    }

    @Transactional
    public Cirurgiao cadastrarCirurgiao(String nome, String registro, String telefone, String email, String area) {
        validarCadastro(nome, registro, telefone, email);
        return profissionais.save(
                new Cirurgiao(null, nome.trim(), registro.trim(), telefone.trim(), email.trim(), area));
    }

    @Transactional(readOnly = true)
    public ProfissionalSaude buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return profissionais.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<ProfissionalSaude> listar() {
        return List.copyOf(profissionais.findAll());
    }

    @Transactional(readOnly = true)
    public List<MedicoEspecialista> listarPorEspecialidade(Especialidade especialidade) {
        if (especialidade == null) {
            throw new IllegalArgumentException("Informe a especialidade.");
        }
        return profissionais.findEspecialistasByEspecialidade(especialidade);
    }

    @Transactional(readOnly = true)
    public List<MedicoEspecialista> listarDisponiveis(Especialidade especialidade, LocalDateTime horario) {
        if (horario == null) {
            throw new IllegalArgumentException("Informe a data e o horário.");
        }
        return listarPorEspecialidade(especialidade).stream()
                .filter(p -> disponibilidade.estaDisponivel(p, horario, null)).toList();
    }

    @Transactional
    public ProfissionalSaude atualizar(Long id, String nome, String telefone, String email) {
        ProfissionalSaude profissional = buscarPorId(id);
        validarContato(nome, telefone, email);
        profissional.editarDados(nome, telefone.trim(), email.trim());
        return profissionais.save(profissional);
    }

    @Transactional
    public void excluir(Long id) {
        ProfissionalSaude profissional = buscarPorId(id);
        if (consultas.existsByMedicoId(id) || internacoes.existsByResponsavelId(id)
                || procedimentos.existsByCirurgiaoId(id) || emergencias.existsByResponsavelId(id)) {
            throw new IllegalStateException("O profissional possui histórico de atendimentos e não pode ser excluído.");
        }
        profissionais.delete(profissional);
    }

    private void validarCadastro(String nome, String registro, String telefone, String email) {
        validarContato(nome, telefone, email);
        String numero = Validacoes.exigirTexto(registro, "o registro profissional");
        if (profissionais.existsByRegistroProfissionalIgnoreCase(numero)) {
            throw new IllegalStateException("Já existe um profissional com este registro.");
        }
    }

    private void validarContato(String nome, String telefone, String email) {
        Validacoes.exigirTexto(nome, "o nome");
        Validacoes.exigirTexto(telefone, "o telefone");
        Validacoes.exigirTexto(email, "o e-mail");
    }
}
