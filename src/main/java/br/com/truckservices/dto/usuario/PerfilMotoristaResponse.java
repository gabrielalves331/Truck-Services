package br.com.truckservices.dto.usuario;

import br.com.truckservices.model.PerfilMotorista;
import java.time.LocalDate;
import org.locationtech.jts.geom.Point;

/** Só é devolvido ao próprio motorista, pois contém a CNH. */
public record PerfilMotoristaResponse(
        String cnhNumero,
        String cnhCategoria,
        LocalDate cnhValidade,
        String cidade,
        String estado,
        String bio,
        boolean disponivel,
        Double latitude,
        Double longitude) {

    public static PerfilMotoristaResponse de(PerfilMotorista perfil) {
        Point local = perfil.getLocalizacaoAtual();
        return new PerfilMotoristaResponse(
                perfil.getCnhNumero(),
                perfil.getCnhCategoria(),
                perfil.getCnhValidade(),
                perfil.getCidade(),
                perfil.getEstado(),
                perfil.getBio(),
                perfil.isDisponivel(),
                local == null ? null : local.getY(),
                local == null ? null : local.getX());
    }
}
