package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "quarto")
public class Quarto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero")
    private String numero;

    @Column(name = "andar")
    private int andar;

    @Column(name = "capacidade_maxima")
    private int capacidadeMaxima;

    @Column(name = "quantidade_atual", nullable = false)
    private int quantidadeAtual = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "situacao", nullable = false)
    private SituacaoQuarto situacao = SituacaoQuarto.DISPONIVEL;

    protected Quarto() {
    }

    public Quarto(Long id, String numero, int andar, int capacidadeMaxima) {
        if (numero == null || numero.isBlank() || capacidadeMaxima <= 0) {
            throw new IllegalArgumentException("Informe o número do quarto e uma capacidade positiva.");
        }
        this.id = id;
        this.numero = numero.trim();
        this.andar = andar;
        this.capacidadeMaxima = capacidadeMaxima;
    }

    public Long getId() { return id; }
    public String getNumero() { return numero; }
    public int getAndar() { return andar; }
    public int getCapacidadeMaxima() { return capacidadeMaxima; }
    public int getQuantidadeAtual() { return quantidadeAtual; }
    public SituacaoQuarto getSituacao() { return situacao; }

    public boolean possuiVaga() {
        return situacao != SituacaoQuarto.MANUTENCAO && quantidadeAtual < capacidadeMaxima;
    }

    // A ocupação só muda por meio da criação de internações e da alta.
    public void admitir(Internacao internacao) {
        if (internacao == null || !pertenceAMim(internacao.getQuarto()) || !internacao.isAtiva()) {
            throw new IllegalArgumentException("A internação deve estar ativa e pertencer a este quarto.");
        }
        if (!possuiVaga()) {
            throw new QuartoSemVagasException("O quarto está sem vagas ou em manutenção.");
        }
        quantidadeAtual++;
        atualizarSituacao();
    }

    public void liberar(Internacao internacao) {
        if (internacao == null || !pertenceAMim(internacao.getQuarto())) {
            throw new IllegalStateException("A internação não ocupa uma vaga neste quarto.");
        }
        if (quantidadeAtual <= 0) {
            throw new IllegalStateException("A internação não ocupa uma vaga neste quarto.");
        }
        quantidadeAtual--;
        atualizarSituacao();
    }

    public void colocarEmManutencao() {
        if (quantidadeAtual > 0) {
            throw new IllegalStateException("Não é possível colocar um quarto com pacientes em manutenção.");
        }
        situacao = SituacaoQuarto.MANUTENCAO;
    }

    public void finalizarManutencao() {
        if (situacao != SituacaoQuarto.MANUTENCAO) {
            throw new IllegalStateException("O quarto não está em manutenção.");
        }
        atualizarSituacao();
    }

    private void atualizarSituacao() {
        situacao = quantidadeAtual == capacidadeMaxima
                ? SituacaoQuarto.OCUPADO : SituacaoQuarto.DISPONIVEL;
    }

    private boolean pertenceAMim(Quarto quarto) {
        if (quarto == null) {
            return false;
        }
        if (id != null && quarto.getId() != null) {
            return id.equals(quarto.getId());
        }
        return quarto == this;
    }

    public void imprimirInformacoes() {
        System.out.printf("Quarto %s, andar %d: %d/%d, %s%n",
                numero, andar, quantidadeAtual, capacidadeMaxima, situacao);
    }
}
