package br.com.hospital.service;

/** Validacoes de texto compartilhadas pelos services. */
public final class Validacoes {

    private Validacoes() {
    }

    public static String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Informe " + campo + ".");
        }
        return valor.trim();
    }
}
