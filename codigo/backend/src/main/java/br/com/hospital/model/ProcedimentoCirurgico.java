package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "procedimento_cirurgico")
public class ProcedimentoCirurgico extends Atendimento {

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "cirurgiao_id")
    private Cirurgiao cirurgiao;

    @Column(name = "descricao")
    private String descricao;

    @Column(name = "tipo_cirurgia")
    private String tipoCirurgia;

    @Column(name = "data_hora_prevista")
    private OffsetDateTime dataHoraPrevista;

    @Column(name = "inicio_efetivo")
    private OffsetDateTime inicioEfetivo;

    @Column(name = "fim_efetivo")
    private OffsetDateTime fimEfetivo;

    @Column(name = "observacoes_pre")
    private String observacoesPre;

    @Column(name = "observacoes_pos")
    private String observacoesPos;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoProcedimento situacao = SituacaoProcedimento.AGENDADO;

    protected ProcedimentoCirurgico() {
    }

    public ProcedimentoCirurgico(Long id, Paciente paciente, Cirurgiao cirurgiao,
            String descricao, String tipoCirurgia, LocalDateTime dataHoraPrevista) {
        super(id, paciente);
        this.cirurgiao = cirurgiao;
        this.descricao = descricao == null ? null : descricao.trim();
        this.tipoCirurgia = tipoCirurgia == null ? null : tipoCirurgia.trim();
        this.dataHoraPrevista = paraOffset(dataHoraPrevista);
        validarCondicoes();
    }

    public Cirurgiao getCirurgiao() { return cirurgiao; }
    public String getDescricao() { return descricao; }
    public String getTipoCirurgia() { return tipoCirurgia; }
    public LocalDateTime getDataHoraPrevista() { return paraLocal(dataHoraPrevista); }
    public LocalDateTime getInicioEfetivo() { return paraLocal(inicioEfetivo); }
    public LocalDateTime getFimEfetivo() { return paraLocal(fimEfetivo); }
    public String getObservacoesPre() { return observacoesPre; }
    public String getObservacoesPos() { return observacoesPos; }
    public SituacaoProcedimento getSituacao() { return situacao; }

    @Override
    public void validarCondicoes() {
        if (cirurgiao == null || descricao == null || descricao.isBlank()
                || tipoCirurgia == null || tipoCirurgia.isBlank() || dataHoraPrevista == null) {
            throw new IllegalArgumentException("Informe cirurgião, descrição, tipo, data e horário previstos.");
        }
    }

    public void iniciar() {
        iniciar(LocalDateTime.now());
    }

    public void iniciar(LocalDateTime inicio) {
        exigirSituacao(SituacaoProcedimento.AGENDADO);
        if (inicio == null) {
            throw new IllegalArgumentException("O horário de início deve ser informado.");
        }
        validarCondicoes();
        inicioEfetivo = paraOffset(inicio);
        situacao = SituacaoProcedimento.EM_ANDAMENTO;
    }

    public void concluir() {
        concluir(LocalDateTime.now());
    }

    public void concluir(LocalDateTime fim) {
        exigirSituacao(SituacaoProcedimento.EM_ANDAMENTO);
        if (fim == null || fim.isBefore(getInicioEfetivo())) {
            throw new IllegalArgumentException("O fim deve ser igual ou posterior ao início do procedimento.");
        }
        fimEfetivo = paraOffset(fim);
        situacao = SituacaoProcedimento.CONCLUIDO;
    }

    public void cancelar() {
        exigirSituacao(SituacaoProcedimento.AGENDADO);
        situacao = SituacaoProcedimento.CANCELADO;
    }

    public void registrarObservacoesPre(String observacoes) {
        exigirSituacao(SituacaoProcedimento.AGENDADO);
        observacoesPre = validarObservacoes(observacoes);
    }

    public void registrarObservacoesPos(String observacoes) {
        exigirSituacao(SituacaoProcedimento.CONCLUIDO);
        observacoesPos = validarObservacoes(observacoes);
    }

    private String validarObservacoes(String observacoes) {
        if (observacoes == null || observacoes.isBlank()) {
            throw new IllegalArgumentException("As observações devem ser informadas.");
        }
        return observacoes.trim();
    }

    private void exigirSituacao(SituacaoProcedimento esperada) {
        if (situacao != esperada) {
            throw new IllegalStateException("O procedimento deve estar em " + esperada + ".");
        }
    }

    private static OffsetDateTime paraOffset(LocalDateTime valor) {
        return valor == null ? null : valor.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    private static LocalDateTime paraLocal(OffsetDateTime valor) {
        return valor == null ? null
                : valor.atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
    }
}
