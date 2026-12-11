package br.edu.utfpr.scava.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "AcessoValidacaoRequest", description = "Placa do veículo que será validada para acesso.")
public record AcessoValidacaoRequest(
        @Schema(description = "Placa lida; obrigatória. Espaços e traços são removidos e as letras convertidas para maiúsculas.",
                example = "ABC1D23", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "A placa é obrigatória.") String placa) {
}
