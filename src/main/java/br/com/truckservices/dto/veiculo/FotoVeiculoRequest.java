package br.com.truckservices.dto.veiculo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** A foto é informada por endereço (URL); não há envio de arquivo. */
public record FotoVeiculoRequest(
        @NotBlank(message = "Informe o endereço da foto")
        @Size(max = 255, message = "O endereço da foto pode ter até 255 caracteres")
        @Pattern(regexp = "https?://\\S+", message = "A foto deve ser um endereço http ou https")
        String url,

        /** Vazio equivale a falso. A primeira foto do veículo sempre vira a principal. */
        Boolean principal) {

    public FotoVeiculoRequest {
        url = url == null ? null : url.strip();
    }
}
