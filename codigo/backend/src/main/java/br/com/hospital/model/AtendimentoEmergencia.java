package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "atendimento_emergencia")
public class AtendimentoEmergencia extends Atendimento {

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridade", nullable = false)
    private PrioridadeEmergencia prioridade;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "responsavel_id")
    private ProfissionalSaude responsavel;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoEmergencia situacao = SituacaoEmergencia.AGUARDANDO_AVALIACAO;

    protected AtendimentoEmergencia() {
    }

    public AtendimentoEmergencia(Long id, Paciente paciente,
            PrioridadeEmergencia prioridade, ProfissionalSaude responsavel) {
        super(id, paciente);
        this.prioridade = prioridade;
        this.responsavel = responsavel;
        validarCondicoes();
    }

    public PrioridadeEmergencia getPrioridade() { return prioridade; }
    public ProfissionalSaude getResponsavel() { return responsavel; }
    public SituacaoEmergencia getSituacao() { return situacao; }

    @Override
    public void validarCondicoes() {
        if (prioridade == null || responsavel == null) {
            throw new IllegalArgumentException("Informe a prioridade e o responsável pela emergência.");
        }
    }

    public void iniciar() {
        if (situacao != SituacaoEmergencia.AGUARDANDO_AVALIACAO) {
            throw new IllegalStateException("A emergência deve estar aguardando avaliação.");
        }
        validarCondicoes();
        situacao = SituacaoEmergencia.EM_ATENDIMENTO;
    }

    public void concluir() {
        if (situacao != SituacaoEmergencia.EM_ATENDIMENTO) {
            throw new IllegalStateException("A emergência deve ser iniciada antes da conclusão.");
        }
        situacao = SituacaoEmergencia.CONCLUIDO;
    }
}
