package br.com.hospital.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "medico_clinico_geral")
public class MedicoClinicoGeral extends ProfissionalSaude {

    protected MedicoClinicoGeral() {
    }

    public MedicoClinicoGeral(
            Long id,
            String nome,
            String registroProfissional,
            String telefone,
            String email) {

        super(id, TipoProfissional.CLINICO_GERAL, nome, registroProfissional, telefone, email);
    }

    public void consulta(ConsultaRotina consulta) {
        if (consulta == null || !pertenceAMim(consulta.getMedico())) {
            throw new IllegalArgumentException("A consulta deve pertencer a este clínico geral.");
        }
        consulta.iniciar();
    }

    public ConsultaEspecializada encaminhar(Long id, Paciente paciente,
            MedicoEspecialista especialista, LocalDateTime dataHora, String motivo) {
        if (especialista == null) {
            throw new IllegalArgumentException("O especialista deve ser informado.");
        }
        return new ConsultaEspecializada(id, paciente, especialista, dataHora,
                motivo, especialista.getEspecialidade());
    }

    private boolean pertenceAMim(ProfissionalSaude medico) {
        return medico != null && medico.getId() != null && medico.getId().equals(getId());
    }
}
