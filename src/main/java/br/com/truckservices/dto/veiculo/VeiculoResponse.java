package br.com.truckservices.dto.veiculo;

import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.TipoVeiculo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Detalhes de um veículo, com as fotos e o motorista. */
public record VeiculoResponse(
        Long id,
        String placa,
        TipoVeiculo tipo,
        String marca,
        String modelo,
        Short ano,
        BigDecimal capacidadeKg,
        BigDecimal capacidadeM3,
        String descricao,
        boolean ativo,
        OffsetDateTime criadoEm,
        List<FotoVeiculoResponse> fotos,
        MotoristaPublicoResponse motorista) {

    public static VeiculoResponse de(Veiculo veiculo, List<FotoVeiculoResponse> fotos,
            MotoristaPublicoResponse motorista) {
        return new VeiculoResponse(
                veiculo.getId(),
                veiculo.getPlaca(),
                veiculo.getTipo(),
                veiculo.getMarca(),
                veiculo.getModelo(),
                veiculo.getAno(),
                veiculo.getCapacidadeKg(),
                veiculo.getCapacidadeM3(),
                veiculo.getDescricao(),
                veiculo.isAtivo(),
                veiculo.getCriadoEm(),
                fotos,
                motorista);
    }
}
