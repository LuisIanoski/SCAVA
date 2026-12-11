package br.edu.utfpr.scava.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "VeiculoRequest", description = "Dados de entrada para cadastro ou atualização de um veículo.")
public record VeiculoRequest(
        @Schema(description = "Placa obrigatória; espaços e traços são removidos e as letras convertidas para maiúsculas.",
                example = "ABC1D23", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "A placa é obrigatória.") String placa,
        @Schema(description = "Nome do proprietário, obrigatório.", example = "Ana Silva", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "O proprietário é obrigatório.") String proprietario,
        @Schema(description = "Unidade ou apartamento do proprietário; opcional.", example = "Apt 102", nullable = true)
        String unidade,
        @Schema(description = "Autorização do veículo. No cadastro, se omitido, assume true; na atualização, preserva o valor atual.",
                example = "true", nullable = true)
        Boolean autorizado) {
}
