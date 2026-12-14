package br.com.truckservices.dto.veiculo;

import jakarta.validation.constraints.NotNull;

public record VeiculoAtivoRequest(
        @NotNull(message = "Informe se o veículo fica ativo") Boolean ativo) {
}
