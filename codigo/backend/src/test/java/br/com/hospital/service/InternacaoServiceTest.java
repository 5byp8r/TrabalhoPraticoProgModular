package br.com.hospital.service;

import static br.com.hospital.service.ServiceFixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import br.com.hospital.model.Internacao;
import br.com.hospital.model.Quarto;
import br.com.hospital.model.QuartoSemVagasException;
import br.com.hospital.model.SituacaoQuarto;
import br.com.hospital.repository.InternacaoRepository;
import br.com.hospital.repository.QuartoRepository;

/**
 * Internações pelo service: vagas, capacidade, alta e internações simultâneas.
 * Repositórios mockados: nada é gravado no banco.
 */
@ExtendWith(MockitoExtension.class)
class InternacaoServiceTest {

    @Mock InternacaoRepository internacoes;
    @Mock QuartoRepository quartos;
    @Mock PacienteService pacientes;
    @Mock ProfissionalSaudeService profissionais;
    @InjectMocks InternacaoService service;

    @BeforeEach
    void prepararCadastros() {
        lenient().when(pacientes.buscarPorId(1L)).thenReturn(paciente(1L));
        lenient().when(profissionais.buscarPorId(10L)).thenReturn(clinico(10L));
        lenient().when(internacoes.save(any())).then(returnsFirstArg());
    }

    @Test
    void internarEmQuartoComVagaOcupaVagaESalva() {
        Quarto quarto = new Quarto(5L, "101", 1, 1);
        when(quartos.findById(5L)).thenReturn(Optional.of(quarto));

        Internacao internacao = service.internar(1L, 10L, 5L, ENTRADA, ENTRADA.plusDays(3), null);

        assertTrue(internacao.isAtiva());
        assertEquals(1, quarto.getQuantidadeAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
        verify(quartos).save(quarto);
        verify(internacoes).save(internacao);
    }

    @Test
    void internarEmQuartoSemVagaLancaQuartoSemVagasExceptionENaoSalva() {
        Quarto quarto = quartoLotado();
        when(quartos.findById(5L)).thenReturn(Optional.of(quarto));

        assertThrows(QuartoSemVagasException.class,
                () -> service.internar(1L, 10L, 5L, ENTRADA, null, null));

        assertEquals(1, quarto.getQuantidadeAtual());
        verify(quartos, never()).save(any());
        verify(internacoes, never()).save(any());
    }

    @Test
    void internarEmQuartoEmManutencaoLancaQuartoSemVagasException() {
        Quarto quarto = new Quarto(5L, "101", 1, 2);
        quarto.colocarEmManutencao();
        when(quartos.findById(5L)).thenReturn(Optional.of(quarto));

        assertThrows(QuartoSemVagasException.class,
                () -> service.internar(1L, 10L, 5L, ENTRADA, null, null));
        verify(internacoes, never()).save(any());
    }

    @Test
    void pacienteComInternacaoAtivaNaoPodeSerInternadoNovamente() {
        Quarto quarto = new Quarto(5L, "101", 1, 2);
        when(quartos.findById(5L)).thenReturn(Optional.of(quarto));
        when(internacoes.existsByPacienteIdAndDataAltaIsNull(1L)).thenReturn(true);

        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> service.internar(1L, 10L, 5L, ENTRADA, null, null));

        assertEquals("O paciente já possui uma internação ativa.", erro.getMessage());
        assertEquals(0, quarto.getQuantidadeAtual());
        verify(internacoes, never()).save(any());
    }

    @Test
    void altaLiberaVagaDoQuartoEPersisteAsDuasEntidades() {
        Quarto quarto = new Quarto(5L, "101", 1, 1);
        Internacao internacao = new Internacao(50L, paciente(1L), clinico(10L), quarto, ENTRADA, null, null);
        quarto.admitir(internacao);
        when(internacoes.findById(50L)).thenReturn(Optional.of(internacao));

        service.darAlta(50L, ENTRADA.plusDays(2));

        assertFalse(internacao.isAtiva());
        assertEquals(0, quarto.getQuantidadeAtual());
        assertTrue(quarto.possuiVaga());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
        verify(quartos).save(quarto);
        verify(internacoes).save(internacao);
    }

    @Test
    void altaDeInternacaoJaEncerradaEhImpedida() {
        Quarto quarto = new Quarto(5L, "101", 1, 1);
        Internacao internacao = new Internacao(50L, paciente(1L), clinico(10L), quarto, ENTRADA, null, null);
        quarto.admitir(internacao);
        internacao.darAlta(ENTRADA);
        when(internacoes.findById(50L)).thenReturn(Optional.of(internacao));

        assertThrows(IllegalStateException.class, () -> service.darAlta(50L, ENTRADA.plusDays(1)));
        verify(internacoes, never()).save(any());
    }

    private static Quarto quartoLotado() {
        Quarto quarto = new Quarto(5L, "101", 1, 1);
        quarto.admitir(new Internacao(40L, paciente(2L), clinico(10L), quarto, ENTRADA, null, null));
        return quarto;
    }
}
