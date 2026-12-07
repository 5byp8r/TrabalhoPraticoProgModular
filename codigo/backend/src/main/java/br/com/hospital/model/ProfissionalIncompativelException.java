package br.com.hospital.model;

/** Profissional sem a especialidade ou habilitação exigida pelo atendimento. */
public class ProfissionalIncompativelException extends RuntimeException {

    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
