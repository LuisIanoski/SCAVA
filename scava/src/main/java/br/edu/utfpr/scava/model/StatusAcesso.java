package br.edu.utfpr.scava.model;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Resultado da verificação de acesso.")
public enum StatusAcesso {
    LIBERADO,
    NEGADO
}
