package br.com.hospital.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "medico_especialista")
public class MedicoEspecialista extends ProfissionalSaude {

    protected MedicoEspecialista() {
    }

    public MedicoEspecialista(
            Long id,
            String nome,
            String registroProfissional,
            String telefone,
            String email,
            Especialidade especialidade) {

        super(id, TipoProfissional.ESPECIALISTA, nome, registroProfissional, telefone, email);

        if (especialidade == null) {
            throw new IllegalArgumentException(
                    "A especialidade deve ser informada.");
        }

        definirEspecialidade(especialidade);
    }

    public void realizaAtend(ConsultaEspecializada consulta) {
        if (consulta == null || !pertenceAMim(consulta.getMedico())) {
            throw new IllegalArgumentException("A consulta deve pertencer a este especialista.");
        }
        consulta.iniciar();
    }

    private boolean pertenceAMim(ProfissionalSaude medico) {
        return medico != null && medico.getId() != null && medico.getId().equals(getId());
    }
}
