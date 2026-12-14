package br.com.truckservices.dto.usuario;

import br.com.truckservices.model.PerfilMotorista;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Locale;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;

public record PerfilMotoristaRequest(
        @NotBlank(message = "Informe o número da CNH")
        @Pattern(regexp = "\\d{11}", message = "A CNH tem 11 números")
        String cnhNumero,

        @NotBlank(message = "Informe a categoria da CNH")
        @Pattern(regexp = "A|B|C|D|E|AB|AC|AD|AE", message = "Categoria de CNH inválida")
        String cnhCategoria,

        @NotNull(message = "Informe a validade da CNH")
        LocalDate cnhValidade,

        @NotBlank(message = "Informe a cidade onde você atua")
        @Size(max = 80, message = "A cidade pode ter até 80 caracteres")
        String cidade,

        @NotBlank(message = "Informe o estado")
        @Pattern(regexp = "[A-Za-z]{2}", message = "Use a sigla do estado, como BA")
        String estado,

        @Size(max = 1000, message = "A apresentação pode ter até 1000 caracteres")
        String bio,

        Boolean disponivel,

        @DecimalMin(value = "-90", message = "Latitude inválida")
        @DecimalMax(value = "90", message = "Latitude inválida")
        Double latitude,

        @DecimalMin(value = "-180", message = "Longitude inválida")
        @DecimalMax(value = "180", message = "Longitude inválida")
        Double longitude) {

    private static final GeometryFactory GEOMETRIA = new GeometryFactory(new PrecisionModel(), 4326);

    public boolean localizacaoIncompleta() {
        return (latitude == null) != (longitude == null);
    }

    /** Sem coordenadas, a localização já gravada é mantida. */
    public void aplicarEm(PerfilMotorista perfil) {
        perfil.setCnhNumero(cnhNumero);
        perfil.setCnhCategoria(cnhCategoria);
        perfil.setCnhValidade(cnhValidade);
        perfil.setCidade(cidade.strip());
        perfil.setEstado(estado.toUpperCase(Locale.ROOT));
        perfil.setBio(bio);
        if (disponivel != null) {
            perfil.setDisponivel(disponivel);
        }
        if (latitude != null && longitude != null) {
            perfil.setLocalizacaoAtual(GEOMETRIA.createPoint(new Coordinate(longitude, latitude)));
        }
    }

    @Override
    public String toString() {
        return "PerfilMotoristaRequest[protegido]";
    }
}
