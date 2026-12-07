package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "paciente")
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome")
    private String nome;

    @Column(name = "cpf")
    private String cpf;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(name = "telefone")
    private String telefone;

    @Column(name = "endereco")
    private String endereco;

    @Column(name = "email")
    private String email;

    @OneToMany(mappedBy = "paciente")
    private final List<Consulta> consultas = new ArrayList<>();

    @OneToMany(mappedBy = "paciente")
    private final List<Internacao> internacoes = new ArrayList<>();

    protected Paciente() {
    }

    public Paciente(
            Long id,
            String nome,
            String cpf,
            LocalDate dataNascimento,
            String telefone,
            String endereco,
            String email) {

        this.id = id;
        this.nome = nome;
        this.cpf = cpf;
        this.dataNascimento = dataNascimento;
        this.telefone = telefone;
        this.endereco = endereco;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getCpf() {
        return cpf;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEndereco() {
        return endereco;
    }

    public String getEmail() {
        return email;
    }

    public void atualizarContato(
            String telefone,
            String endereco,
            String email) {

        this.telefone = telefone;
        this.endereco = endereco;
        this.email = email;
    }

    public List<Consulta> getConsultas() {
        return List.copyOf(consultas);
    }

    public List<Internacao> getInternacoes() {
        return List.copyOf(internacoes);
    }

    public void editarDados(String nome, String telefone, String endereco, String email) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome deve ser informado.");
        }
        this.nome = nome.trim();
        atualizarContato(telefone, endereco, email);
    }

    public void imprimirDados() {
        System.out.printf("Paciente %s: %s, CPF %s, nascimento %s, telefone %s, endereço %s, e-mail %s%n",
                id, nome, cpf, dataNascimento, telefone, endereco, email);
    }
}
