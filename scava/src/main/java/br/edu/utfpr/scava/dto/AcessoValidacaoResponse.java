package br.edu.utfpr.scava.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "AcessoValidacaoResponse", description = "Dados do veículo autorizado para exibição no painel de acesso.")
public record AcessoValidacaoResponse(String placa, String proprietario, String unidade) {
}
