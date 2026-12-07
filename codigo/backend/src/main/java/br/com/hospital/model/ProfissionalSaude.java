package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "profissional_saude")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class ProfissionalSaude {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoProfissional tipo;

    @Enumerated(EnumType.STRING)
    @Column(name = "especialidade")
    private Especialidade especialidade;

    @Column(name = "nome")
    private String nome;

    @Column(name = "registro_profissional")
    private String registroProfissional;

    @Column(name = "telefone")
    private String telefone;

    @Column(name = "email")
    private String email;

    @OneToMany(mappedBy = "medico")
    private final List<Consulta> consultas = new ArrayList<>();

    @OneToMany(mappedBy = "responsavel")
    private final List<Internacao> internacoes = new ArrayList<>();

    protected ProfissionalSaude() {
    }

    protected ProfissionalSaude(
            Long id,
            TipoProfissional tipo,
            String nome,
            String registroProfissional,
            String telefone,
            String email) {

        this.id = id;
        this.tipo = tipo;
        this.nome = nome;
        this.registroProfissional = registroProfissional;
        this.telefone = telefone;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public TipoProfissional getTipo() {
        return tipo;
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    protected void definirEspecialidade(Especialidade especialidade) {
        this.especialidade = especialidade;
    }

    public String getNome() {
        return nome;
    }

    public String getRegistroProfissional() {
        return registroProfissional;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }

    public void atualizarContato(String telefone, String email) {
        this.telefone = telefone;
        this.email = email;
    }

    public List<Consulta> getConsultas() {
        return List.copyOf(consultas);
    }

    public List<Internacao> getInternacoes() {
        return List.copyOf(internacoes);
    }

    public void editarDados(String nome, String telefone, String email) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome deve ser informado.");
        }
        this.nome = nome.trim();
        atualizarContato(telefone, email);
    }

    public void imprimirInformacoes() {
        System.out.printf("Profissional %s: %s, registro %s, telefone %s, e-mail %s%n",
                id, nome, registroProfissional, telefone, email);
    }

    public void imprimirAtendimentos() {
        consultas.forEach(Consulta::imprimirInformacoes);
        internacoes.forEach(Internacao::imprimirInformacoes);
    }
}
