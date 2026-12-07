package br.com.hospital.service;

import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.Quarto;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.QuartoRepository;

@Service
public class QuartoService {

    private final QuartoRepository quartos;
    private final InternacaoRepository internacoes;

    public QuartoService(QuartoRepository quartos, InternacaoRepository internacoes) {
        this.quartos = quartos;
        this.internacoes = internacoes;
    }

    @Transactional
    public Quarto cadastrar(String numero, int andar, int capacidadeMaxima) {
        String identificacao = Validacoes.exigirTexto(numero, "o número do quarto");
        if (quartos.existsByNumeroIgnoreCase(identificacao)) {
            throw new IllegalStateException("Já existe um quarto com este número.");
        }
        return quartos.save(new Quarto(null, identificacao, andar, capacidadeMaxima));
    }

    @Transactional(readOnly = true)
    public Quarto buscarPorId(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("O identificador deve ser informado.");
        }
        return quartos.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Registro não encontrado: " + id));
    }

    @Transactional(readOnly = true)
    public List<Quarto> listar() {
        return List.copyOf(quartos.findAll());
    }

    @Transactional(readOnly = true)
    public List<Quarto> listarDisponiveis() {
        return quartos.findAll().stream().filter(Quarto::possuiVaga).toList();
    }

    @Transactional(readOnly = true)
    public List<Internacao> listarInternacoesAtivas(Long id) {
        buscarPorId(id);
        return List.copyOf(internacoes.findByQuartoIdAndDataAltaIsNull(id));
    }

    @Transactional
    public void colocarEmManutencao(Long id) {
        Quarto quarto = buscarPorId(id);
        quarto.colocarEmManutencao();
        quartos.save(quarto);
    }

    @Transactional
    public void finalizarManutencao(Long id) {
        Quarto quarto = buscarPorId(id);
        quarto.finalizarManutencao();
        quartos.save(quarto);
    }

    @Transactional
    public void excluir(Long id) {
        Quarto quarto = buscarPorId(id);
        if (internacoes.existsByQuartoId(id)) {
            throw new IllegalStateException("O quarto possui histórico de internações e não pode ser excluído.");
        }
        quartos.delete(quarto);
    }
}
