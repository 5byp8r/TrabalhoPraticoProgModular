package br.com.hospital.repository;

import br.com.hospital.model.AtendimentoEmergencia;
import br.com.hospital.model.SituacaoEmergencia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AtendimentoEmergenciaRepository extends JpaRepository<AtendimentoEmergencia, Long> {

    List<AtendimentoEmergencia> findBySituacao(SituacaoEmergencia situacao);

    boolean existsByResponsavelIdAndSituacao(Long responsavelId, SituacaoEmergencia situacao);

    List<AtendimentoEmergencia> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByResponsavelId(Long responsavelId);
}
