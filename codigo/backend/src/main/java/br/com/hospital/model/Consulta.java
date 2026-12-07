package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "consulta")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Consulta extends Atendimento {

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "medico_id")
    private ProfissionalSaude medico;

    @Column(name = "data")
    private LocalDate data;

    @Column(name = "horario")
    private LocalTime horario;

    @Column(name = "motivo")
    private String motivo;

    @Column(name = "observacoes")
    private String observacoes;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoConsulta situacao = SituacaoConsulta.AGENDADA;

    protected Consulta() {
    }

    protected Consulta(Long id, Paciente paciente, ProfissionalSaude medico,
            LocalDateTime dataHora, String motivo) {
        super(id, paciente);
        if (medico == null || dataHora == null || motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Informe médico, data, horário e motivo da consulta.");
        }
        this.medico = medico;
        this.data = dataHora.toLocalDate();
        this.horario = dataHora.toLocalTime();
        this.motivo = motivo.trim();
    }

    public ProfissionalSaude getMedico() { return medico; }

    public LocalDate getData() { return data; }

    public LocalTime getHorario() { return horario; }

    public LocalDateTime getDataHora() {
        return (data == null || horario == null) ? null : LocalDateTime.of(data, horario);
    }

    public String getMotivo() { return motivo; }
    public String getObservacoes() { return observacoes; }
    public SituacaoConsulta getSituacao() { return situacao; }

    public void confirmar() {
        exigirSituacao(SituacaoConsulta.AGENDADA);
        situacao = SituacaoConsulta.CONFIRMADA;
    }

    public void iniciar() {
        exigirPendente();
        validarCondicoes();
        situacao = SituacaoConsulta.EM_ATENDIMENTO;
    }

    public void concluir() {
        exigirSituacao(SituacaoConsulta.EM_ATENDIMENTO);
        situacao = SituacaoConsulta.CONCLUIDA;
    }

    public void cancelar() {
        exigirPendente();
        situacao = SituacaoConsulta.CANCELADA;
    }

    public void registrarNaoComparecimento() {
        exigirPendente();
        situacao = SituacaoConsulta.NAO_COMPARECEU;
    }

    /** Um novo agendamento é explícito; nunca reabre uma consulta já concluída. */
    public void agendarConsulta(LocalDateTime novaDataHora) {
        if (situacao == SituacaoConsulta.EM_ATENDIMENTO || situacao == SituacaoConsulta.CONCLUIDA) {
            throw new IllegalStateException("Não é possível reagendar uma consulta iniciada ou concluída.");
        }
        if (novaDataHora == null) {
            throw new IllegalArgumentException("A data e o horário devem ser informados.");
        }
        validarCondicoes();
        this.data = novaDataHora.toLocalDate();
        this.horario = novaDataHora.toLocalTime();
        observacoes = null;
        situacao = SituacaoConsulta.AGENDADA;
    }

    public void registrarObservacoes(String observacoes) {
        if (situacao != SituacaoConsulta.EM_ATENDIMENTO && situacao != SituacaoConsulta.CONCLUIDA) {
            throw new IllegalStateException("As observações exigem uma consulta iniciada ou concluída.");
        }
        if (observacoes == null || observacoes.isBlank()) {
            throw new IllegalArgumentException("As observações devem ser informadas.");
        }
        this.observacoes = observacoes.trim();
    }

    /** Centraliza o controle sem permitir alterações diretas no atributo situação. */
    public void controlarConsulta(SituacaoConsulta novaSituacao) {
        if (novaSituacao == null) {
            throw new IllegalArgumentException("A situação deve ser informada.");
        }
        switch (novaSituacao) {
            case CONFIRMADA -> confirmar();
            case EM_ATENDIMENTO -> iniciar();
            case CONCLUIDA -> concluir();
            case CANCELADA -> cancelar();
            case NAO_COMPARECEU -> registrarNaoComparecimento();
            case AGENDADA -> throw new IllegalStateException("Use agendarConsulta para informar o novo agendamento.");
        }
    }

    private void exigirPendente() {
        if (situacao != SituacaoConsulta.AGENDADA && situacao != SituacaoConsulta.CONFIRMADA) {
            throw new IllegalStateException("A consulta deve estar agendada ou confirmada.");
        }
    }

    private void exigirSituacao(SituacaoConsulta esperada) {
        if (situacao != esperada) {
            throw new IllegalStateException("A consulta deve estar em " + esperada + ".");
        }
    }

    public void imprimirInformacoes() {
        System.out.printf("Consulta %s: %s, médico %s, %s, %s%n",
                getId(), getPaciente().getNome(), medico.getNome(), getDataHora(), situacao);
    }
}
