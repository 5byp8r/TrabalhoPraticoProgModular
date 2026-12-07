package br.com.hospital.model;

/** Tentativa de internar paciente em quarto sem vagas disponíveis. */
public class QuartoSemVagasException extends RuntimeException {

    public QuartoSemVagasException(String mensagem) {
        super(mensagem);
    }
}
