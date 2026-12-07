package br.com.hospital.repository;

import br.com.hospital.model.Consulta;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    /** Consultas ativas (nao canceladas/ausentes) do medico no exato dia e horario. */
    @Query("""
            select count(c) > 0 from Consulta c
            where c.medico.id = :medicoId
              and c.data = :data
              and c.horario = :horario
              and c.situacao not in (
                br.com.hospital.model.SituacaoConsulta.CANCELADA,
                br.com.hospital.model.SituacaoConsulta.NAO_COMPARECEU)
              and (:ignorarId is null or c.id <> :ignorarId)
            """)
    boolean existeConflitoHorario(@Param("medicoId") Long medicoId,
            @Param("data") LocalDate data,
            @Param("horario") LocalTime horario,
            @Param("ignorarId") Long ignorarId);

    boolean existsByMedicoIdAndSituacao(Long medicoId,
            br.com.hospital.model.SituacaoConsulta situacao);

    /** Consultas ativas (nao canceladas/ausentes) do paciente no exato dia e horario. */
    @Query("""
            select count(c) > 0 from Consulta c
            where c.paciente.id = :pacienteId
              and c.data = :data
              and c.horario = :horario
              and c.situacao not in (
                br.com.hospital.model.SituacaoConsulta.CANCELADA,
                br.com.hospital.model.SituacaoConsulta.NAO_COMPARECEU)
              and (:ignorarId is null or c.id <> :ignorarId)
            """)
    boolean existeConflitoHorarioPaciente(@Param("pacienteId") Long pacienteId,
            @Param("data") LocalDate data,
            @Param("horario") LocalTime horario,
            @Param("ignorarId") Long ignorarId);

    List<Consulta> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByMedicoId(Long medicoId);
}
