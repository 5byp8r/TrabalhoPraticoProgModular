package br.com.hospital.repository;

import br.com.hospital.model.Internacao;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InternacaoRepository extends JpaRepository<Internacao, Long> {

    List<Internacao> findByDataAltaIsNull();

    Optional<Internacao> findByPacienteIdAndDataAltaIsNull(Long pacienteId);

    boolean existsByPacienteIdAndDataAltaIsNull(Long pacienteId);

    List<Internacao> findByPacienteId(Long pacienteId);

    boolean existsByPacienteId(Long pacienteId);

    List<Internacao> findByQuartoIdAndDataAltaIsNull(Long quartoId);

    boolean existsByQuartoId(Long quartoId);

    boolean existsByResponsavelId(Long responsavelId);
}
