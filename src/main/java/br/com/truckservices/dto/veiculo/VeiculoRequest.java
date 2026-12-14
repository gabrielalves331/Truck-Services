package br.com.truckservices.dto.veiculo;

import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.TipoVeiculo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Locale;

/** Usado no cadastro (POST) e na edição (PUT, que substitui todos os campos). */
public record VeiculoRequest(
        @NotBlank(message = "Informe a placa")
        @Pattern(regexp = "[A-Z]{3}[0-9][A-Z0-9][0-9]{2}",
                message = "Placa inválida. Exemplos: ABC1D23 ou ABC-1234")
        String placa,

        @NotNull(message = "Informe o tipo do veículo")
        TipoVeiculo tipo,

        @NotBlank(message = "Informe a marca")
        @Size(max = 60, message = "A marca pode ter até 60 caracteres")
        String marca,

        @NotBlank(message = "Informe o modelo")
        @Size(max = 60, message = "O modelo pode ter até 60 caracteres")
        String modelo,

        @Min(value = 1950, message = "Ano inválido")
        @Max(value = 2100, message = "Ano inválido")
        Short ano,

        @NotNull(message = "Informe a capacidade em kg")
        @DecimalMin(value = "0.01", message = "A capacidade em kg deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Capacidade em kg inválida")
        BigDecimal capacidadeKg,

        @DecimalMin(value = "0.0", message = "A capacidade em m³ não pode ser negativa")
        @Digits(integer = 6, fraction = 2, message = "Capacidade em m³ inválida")
        BigDecimal capacidadeM3,

        @Size(max = 1000, message = "A descrição pode ter até 1000 caracteres")
        String descricao) {

    /** A placa é guardada em maiúsculas e sem hífen. */
    public VeiculoRequest {
        placa = placa == null ? null : placa.strip().replace("-", "").toUpperCase(Locale.ROOT);
    }

    public void aplicarEm(Veiculo veiculo) {
        veiculo.setPlaca(placa);
        veiculo.setTipo(tipo);
        veiculo.setMarca(marca.strip());
        veiculo.setModelo(modelo.strip());
        veiculo.setAno(ano);
        veiculo.setCapacidadeKg(capacidadeKg);
        veiculo.setCapacidadeM3(capacidadeM3);
        veiculo.setDescricao(descricao);
    }
}
