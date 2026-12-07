package br.com.hospital.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "consulta_especializada")
public class ConsultaEspecializada extends Consulta {

    @Enumerated(EnumType.STRING)
    @Column(name = "especialidade", nullable = false)
    private Especialidade especialidade;

    protected ConsultaEspecializada() {
    }

    public ConsultaEspecializada(Long id, Paciente paciente, ProfissionalSaude medico,
            LocalDateTime dataHora, String motivo, Especialidade especialidade) {
        super(id, paciente, medico, dataHora, motivo);
        this.especialidade = especialidade;
        validarCondicoes();
    }

    public Especialidade getEspecialidade() {
        return especialidade;
    }

    @Override
    public void validarCondicoes() {
        if (especialidade == null) {
            throw new IllegalArgumentException("A especialidade da consulta deve ser informada.");
        }
        if (!(getMedico() instanceof MedicoEspecialista especialista)
                || especialista.getEspecialidade() != especialidade) {
            throw new ProfissionalIncompativelException("O médico deve ser especialista na área solicitada.");
        }
    }
}
