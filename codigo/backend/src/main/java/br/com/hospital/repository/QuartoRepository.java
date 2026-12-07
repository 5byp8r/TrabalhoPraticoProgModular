package br.com.hospital.repository;

import br.com.hospital.model.Quarto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuartoRepository extends JpaRepository<Quarto, Long> {

    boolean existsByNumeroIgnoreCase(String numero);
}
