package br.com.hospital.repository;

import br.com.hospital.model.ProcedimentoCirurgico;
import br.com.hospital.model.SituacaoProcedimento;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcedimentoCirurgicoRepository extends JpaRepository<ProcedimentoCirurgico, Long> {

    /** Procedimentos nao cancelados do cirurgiao previstos para o exato instante. */
    @Query("""
            select count(p) > 0 from ProcedimentoCirurgico p
            where p.cirurgiao.id = :cirurgiaoId
              and p.dataHoraPrevista = :instante
              and p.situacao <> br.com.hospital.model.SituacaoProcedimento.CANCELADO
              and (:ignorarId is null or p.id <> :ignorarId)
            """)
    boolean existeConflitoHorario(@Param("cirurgiaoId") Long cirurgiaoId,
            @Param("instante") OffsetDateTime instante,
            @Param("ignorarId") Long ignorarId);

    boolean existsByCirurgiaoIdAndSituacao(Long cirurgiaoId, SituacaoProcedimento situacao);

    /** Procedimentos nao cancelados do paciente previstos para o exato instante. */
    @Query("""
            select count(p) > 0 from ProcedimentoCirurgico p
            where p.paciente.id = :pacienteId
              and p.dataHoraPrevista = :instante
              and p.situacao <> br.com.hospital.model.SituacaoProcedimento.CANCELADO
              and (:ignorarId is null or p.id <> :ignorarId)
            """)
    boolean existeConflitoHorarioPaciente(@Param("pacienteId") Long pacienteId,
            @Param("instante") OffsetDateTime instante,
            @Param("ignorarId") Long ignorarId);

    List<ProcedimentoCirurgico> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByCirurgiaoId(Long cirurgiaoId);
}
