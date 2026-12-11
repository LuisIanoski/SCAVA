package br.edu.utfpr.scava.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import br.edu.utfpr.scava.model.Veiculo;

@Schema(name = "VeiculoResponse", description = "Dados de um veículo cadastrado.")
public record VeiculoResponse(Long id, String placa, String proprietario, String unidade, Boolean autorizado) {

    public static VeiculoResponse from(Veiculo veiculo) {
        return new VeiculoResponse(
                veiculo.getId(),
                veiculo.getPlaca(),
                veiculo.getProprietario(),
                veiculo.getUnidade(),
                veiculo.getAutorizado());
    }
}
