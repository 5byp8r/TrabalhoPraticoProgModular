package br.com.hospital.model;

/** Profissional ou paciente já ocupado no horário solicitado. */
public class AtendimentoIndisponivelException extends RuntimeException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
