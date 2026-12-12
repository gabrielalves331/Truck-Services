package br.com.truckservices.dto.veiculo;

import br.com.truckservices.model.FotoVeiculo;

public record FotoVeiculoResponse(Long id, String url, boolean principal) {

    public static FotoVeiculoResponse de(FotoVeiculo foto) {
        return new FotoVeiculoResponse(foto.getId(), foto.getUrl(), foto.isPrincipal());
    }
}
