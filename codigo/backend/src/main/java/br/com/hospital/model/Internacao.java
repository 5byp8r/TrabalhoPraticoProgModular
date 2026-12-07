package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "internacao")
public class Internacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "responsavel_id")
    private ProfissionalSaude responsavel;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;

    @Column(name = "data_entrada")
    private LocalDate dataEntrada;

    @Column(name = "previsao_alta")
    private LocalDate previsaoAlta;

    @Column(name = "data_alta")
    private LocalDate dataAlta;

    @Column(name = "observacoes")
    private String observacoes;

    protected Internacao() {
    }

    public Internacao(Long id, Paciente paciente, ProfissionalSaude responsavel,
            Quarto quarto, LocalDate dataEntrada, LocalDate previsaoAlta, String observacoes) {
        if (paciente == null || responsavel == null || quarto == null || dataEntrada == null) {
            throw new IllegalArgumentException("Informe paciente, responsável, quarto e data de entrada.");
        }
        if (previsaoAlta != null && previsaoAlta.isBefore(dataEntrada)) {
            throw new IllegalArgumentException("A previsão de alta não pode anteceder a entrada.");
        }
        this.id = id;
        this.paciente = paciente;
        this.responsavel = responsavel;
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
        this.previsaoAlta = previsaoAlta;
        this.observacoes = observacoes;
    }

    public Long getId() { return id; }
    public Paciente getPaciente() { return paciente; }
    public ProfissionalSaude getResponsavel() { return responsavel; }
    public LocalDate getDataEntrada() { return dataEntrada; }
    public LocalDate getPrevisaoAlta() { return previsaoAlta; }
    public LocalDate getDataAlta() { return dataAlta; }
    public String getObservacoes() { return observacoes; }
    public Quarto getQuarto() { return quarto; }
    public boolean isAtiva() { return dataAlta == null; }

    public void registrarObservacoes(String observacoes) {
        if (observacoes == null || observacoes.isBlank()) {
            throw new IllegalArgumentException("As observações devem ser informadas.");
        }
        this.observacoes = observacoes.trim();
    }

    public void darAlta() {
        darAlta(LocalDate.now());
    }

    public void darAlta(LocalDate dataAlta) {
        if (!isAtiva()) {
            throw new IllegalStateException("A internação já recebeu alta.");
        }
        if (dataAlta == null || dataAlta.isBefore(dataEntrada)) {
            throw new IllegalArgumentException("A alta deve ser igual ou posterior à entrada.");
        }
        quarto.liberar(this);
        this.dataAlta = dataAlta;
    }

    public void imprimirInformacoes() {
        System.out.printf("Internação %s: %s, quarto %s, entrada %s, alta %s%n",
                id, paciente.getNome(), quarto.getNumero(), dataEntrada, dataAlta);
    }
}
