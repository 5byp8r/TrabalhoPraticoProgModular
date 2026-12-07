package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cirurgiao")
public class Cirurgiao extends ProfissionalSaude {

    @Column(name = "area_cirurgica")
    private String areaCirurgica;

    @OneToMany(mappedBy = "cirurgiao")
    private final List<ProcedimentoCirurgico> procedimentos = new ArrayList<>();

    protected Cirurgiao() {
    }

    public Cirurgiao(
            Long id,
            String nome,
            String registroProfissional,
            String telefone,
            String email,
            String areaCirurgica) {

        super(id, TipoProfissional.CIRURGIAO, nome, registroProfissional, telefone, email);

        if (areaCirurgica == null || areaCirurgica.isBlank()) {
            throw new IllegalArgumentException(
                    "A área cirúrgica deve ser informada.");
        }

        this.areaCirurgica = areaCirurgica.trim();
    }

    public String getAreaCirurgica() {
        return areaCirurgica;
    }

    public List<ProcedimentoCirurgico> getProcedimentos() {
        return List.copyOf(procedimentos);
    }

    public void realizaProce(ProcedimentoCirurgico procedimento) {
        if (procedimento == null || !pertenceAMim(procedimento.getCirurgiao())) {
            throw new IllegalArgumentException("O procedimento deve pertencer a este cirurgião.");
        }
        procedimento.iniciar();
    }

    private boolean pertenceAMim(ProfissionalSaude profissional) {
        return profissional != null && profissional.getId() != null
                && profissional.getId().equals(getId());
    }
}
