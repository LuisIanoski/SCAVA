package br.edu.utfpr.scava.exception;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ApiError", description = "Erro retornado pela API.")
public record ApiError(int codigo, String mensagem) {
}
