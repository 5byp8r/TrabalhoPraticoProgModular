package br.com.hospital.model;

import static br.com.hospital.model.ModelFixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Regras de internação que vivem nas entidades Quarto e Internacao:
 * vagas, capacidade máxima, alta e manutenção. Testes puros, sem Spring nem banco.
 */
class InternacaoTest {

    // ----- Disponibilidade de vagas -----

    @Test
    void quartoComVagaAceitaInternacao() {
        Quarto quarto = new Quarto(1L, "101", 1, 2);
        assertTrue(quarto.possuiVaga());

        Internacao internacao = internar(paciente(), quarto);

        assertTrue(internacao.isAtiva());
        assertEquals(1, quarto.getQuantidadeAtual());
        assertTrue(quarto.possuiVaga());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
    }

    @Test
    void quartoSemVagaLancaQuartoSemVagasException() {
        Quarto quarto = new Quarto(1L, "101", 1, 1);
        internar(paciente(), quarto);
        assertFalse(quarto.possuiVaga());

        Internacao outra = new Internacao(8L, paciente(), clinico(), quarto, ENTRADA, null, null);

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class, () -> quarto.admitir(outra));
        assertEquals("O quarto está sem vagas ou em manutenção.", erro.getMessage());
        assertEquals(1, quarto.getQuantidadeAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
    }

    @Test
    void quartoEmManutencaoNaoPossuiVagaELancaQuartoSemVagasException() {
        Quarto quarto = new Quarto(1L, "101", 1, 2);
        quarto.colocarEmManutencao();
        assertFalse(quarto.possuiVaga());

        assertThrows(QuartoSemVagasException.class, () -> internar(paciente(), quarto));
        assertEquals(0, quarto.getQuantidadeAtual());

        quarto.finalizarManutencao();
        assertTrue(quarto.possuiVaga());
        internar(paciente(), quarto);
        assertEquals(1, quarto.getQuantidadeAtual());
    }

    @Test
    void quartoOcupadoNaoPodeEntrarEmManutencao() {
        Quarto quarto = new Quarto(1L, "101", 1, 2);
        Internacao internacao = internar(paciente(), quarto);

        assertThrows(IllegalStateException.class, quarto::colocarEmManutencao);

        internacao.darAlta(ENTRADA);
        quarto.colocarEmManutencao();
        assertEquals(SituacaoQuarto.MANUTENCAO, quarto.getSituacao());
    }

    // ----- Capacidade máxima -----

    @Test
    void ocupacaoNuncaUltrapassaCapacidadeMaxima() {
        Quarto quarto = new Quarto(1L, "101", 1, 3);
        for (int i = 0; i < 3; i++) {
            internar(paciente(), quarto);
        }
        assertEquals(3, quarto.getQuantidadeAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());

        assertThrows(QuartoSemVagasException.class, () -> internar(paciente(), quarto));
        assertEquals(quarto.getCapacidadeMaxima(), quarto.getQuantidadeAtual());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void capacidadeDeveSerPositiva(int capacidade) {
        assertThrows(IllegalArgumentException.class, () -> new Quarto(1L, "101", 1, capacidade));
    }

    // ----- Registro de alta e atualização da disponibilidade -----

    @Test
    void altaLiberaVagaEAtualizaSituacaoDoQuarto() {
        Quarto quarto = new Quarto(1L, "101", 1, 1);
        Internacao internacao = internar(paciente(), quarto);
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());

        internacao.darAlta(ENTRADA.plusDays(1));

        assertFalse(internacao.isAtiva());
        assertEquals(ENTRADA.plusDays(1), internacao.getDataAlta());
        assertEquals(0, quarto.getQuantidadeAtual());
        assertTrue(quarto.possuiVaga());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());

        // a vaga liberada pode ser usada por outro paciente
        internar(paciente(), quarto);
        assertEquals(1, quarto.getQuantidadeAtual());
    }

    @Test
    void altaRepetidaOuComDataInvalidaEImpedidaSemAlterarOcupacao() {
        Quarto quarto = new Quarto(1L, "101", 1, 2);
        Internacao internacao = internar(paciente(), quarto);

        assertThrows(IllegalArgumentException.class, () -> internacao.darAlta(ENTRADA.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> internacao.darAlta(null));
        assertTrue(internacao.isAtiva());
        assertEquals(1, quarto.getQuantidadeAtual());

        internacao.darAlta(ENTRADA);
        assertThrows(IllegalStateException.class, () -> internacao.darAlta(ENTRADA.plusDays(1)));
        assertEquals(0, quarto.getQuantidadeAtual());
    }

    // ----- Dados obrigatórios -----

    @Test
    void internacaoExigePacienteResponsavelQuartoEEntrada() {
        Quarto quarto = new Quarto(1L, "101", 1, 1);
        assertThrows(IllegalArgumentException.class, () -> new Internacao(1L, null, clinico(), quarto, ENTRADA, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Internacao(1L, paciente(), null, quarto, ENTRADA, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Internacao(1L, paciente(), clinico(), null, ENTRADA, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Internacao(1L, paciente(), clinico(), quarto, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Internacao(1L, paciente(), clinico(), quarto,
                ENTRADA, ENTRADA.minusDays(1), null));
        assertEquals(0, quarto.getQuantidadeAtual());
    }
}
