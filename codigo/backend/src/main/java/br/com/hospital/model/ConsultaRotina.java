package br.com.hospital.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "consulta_rotina")
public class ConsultaRotina extends Consulta {

    protected ConsultaRotina() {
    }

    public ConsultaRotina(Long id, Paciente paciente, ProfissionalSaude medico,
            LocalDateTime dataHora, String motivo) {
        super(id, paciente, medico, dataHora, motivo);
        validarCondicoes();
    }

    @Override
    public void validarCondicoes() {
        if (!(getMedico() instanceof MedicoClinicoGeral)) {
            throw new ProfissionalIncompativelException("A consulta de rotina deve ser realizada por um clínico geral.");
        }
    }
}
