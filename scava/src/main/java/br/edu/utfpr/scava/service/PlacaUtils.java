package br.edu.utfpr.scava.service;

import java.util.Locale;

import br.edu.utfpr.scava.exception.RequisicaoInvalidaException;

final class PlacaUtils {

    private PlacaUtils() {
    }

    static String normalizar(String placa) {
        if (placa == null) {
            throw new RequisicaoInvalidaException("A placa é obrigatória.");
        }

        String placaNormalizada = placa.replaceAll("[\\s-]+", "").toUpperCase(Locale.ROOT);
        if (placaNormalizada.isEmpty()) {
            throw new RequisicaoInvalidaException("A placa não pode ficar vazia após a normalização.");
        }
        return placaNormalizada;
    }
}
