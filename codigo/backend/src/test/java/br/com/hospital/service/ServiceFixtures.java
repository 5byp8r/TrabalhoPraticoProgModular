package br.com.hospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import br.com.hospital.model.Cirurgiao;
import br.com.hospital.model.Especialidade;
import br.com.hospital.model.MedicoClinicoGeral;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.Paciente;

/** Objetos de domínio usados nos testes de service (sem banco: os repositórios são mocks). */
final class ServiceFixtures {

    static final LocalDateTime HORARIO = LocalDateTime.of(2026, 11, 5, 10, 0);
    static final LocalDate ENTRADA = HORARIO.toLocalDate();

    private ServiceFixtures() { }

    static Paciente paciente(long id) {
        return new Paciente(id, "Paciente " + id, "0000000000" + id, LocalDate.of(1990, 1, 1),
                "31999999999", "Rua A", "paciente" + id + "@example.com");
    }

    static MedicoClinicoGeral clinico(long id) {
        return new MedicoClinicoGeral(id, "Clínico " + id, "CRM-C" + id, "31988888888", "clinico@example.com");
    }

    static MedicoEspecialista especialista(long id, Especialidade especialidade) {
        return new MedicoEspecialista(id, "Especialista " + id, "CRM-E" + id, "31977777777",
                "especialista@example.com", especialidade);
    }

    static Cirurgiao cirurgiao(long id) {
        return new Cirurgiao(id, "Cirurgião " + id, "CRM-X" + id, "31966666666", "cirurgiao@example.com", "Geral");
    }
}
