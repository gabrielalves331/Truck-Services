package br.com.truckservices.dto.veiculo;

import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.TipoVeiculo;
import java.math.BigDecimal;

/**
 * Item de lista: resultado da busca e "meus veículos".
 * distanciaKm só vem preenchida na busca com coordenadas; motorista só vem na busca.
 */
public record VeiculoResumoResponse(
        Long id,
        String placa,
        TipoVeiculo tipo,
        String marca,
        String modelo,
        Short ano,
        BigDecimal capacidadeKg,
        BigDecimal capacidadeM3,
        boolean ativo,
        String fotoPrincipalUrl,
        Double distanciaKm,
        MotoristaPublicoResponse motorista) {

    public static VeiculoResumoResponse de(Veiculo veiculo, String fotoPrincipalUrl,
            Double distanciaKm, MotoristaPublicoResponse motorista) {
        return new VeiculoResumoResponse(
                veiculo.getId(),
                veiculo.getPlaca(),
                veiculo.getTipo(),
                veiculo.getMarca(),
                veiculo.getModelo(),
                veiculo.getAno(),
                veiculo.getCapacidadeKg(),
                veiculo.getCapacidadeM3(),
                veiculo.isAtivo(),
                fotoPrincipalUrl,
                distanciaKm,
                motorista);
    }
}
