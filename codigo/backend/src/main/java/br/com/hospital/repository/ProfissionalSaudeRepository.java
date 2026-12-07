package br.com.hospital.repository;

import br.com.hospital.model.Especialidade;
import br.com.hospital.model.MedicoEspecialista;
import br.com.hospital.model.ProfissionalSaude;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfissionalSaudeRepository extends JpaRepository<ProfissionalSaude, Long> {

    boolean existsByRegistroProfissional(String registroProfissional);

    @Query("select count(p) > 0 from ProfissionalSaude p "
            + "where upper(p.registroProfissional) = upper(:registro)")
    boolean existsByRegistroProfissionalIgnoreCase(@Param("registro") String registro);

    @Query("select m from MedicoEspecialista m where m.especialidade = :especialidade")
    List<MedicoEspecialista> findEspecialistasByEspecialidade(
            @Param("especialidade") Especialidade especialidade);
}
