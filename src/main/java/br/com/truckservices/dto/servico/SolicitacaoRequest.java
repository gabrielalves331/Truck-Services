package br.com.truckservices.dto.servico;

import br.com.truckservices.model.Servico;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/** Pedido de transporte feito por um demandante a um veículo escolhido. */
public record SolicitacaoRequest(
        @NotNull(message = "Escolha o veículo")
        Long veiculoId,

        @NotBlank(message = "Informe o tipo de carga")
        @Size(max = 60, message = "O tipo de carga pode ter até 60 caracteres")
        String tipoCarga,

        @Size(max = 1000, message = "A descrição pode ter até 1000 caracteres")
        String descricaoCarga,

        @DecimalMin(value = "0.01", message = "O peso deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "Peso inválido")
        BigDecimal pesoKg,

        @DecimalMin(value = "0.0", message = "O volume não pode ser negativo")
        @Digits(integer = 6, fraction = 2, message = "Volume inválido")
        BigDecimal volumeM3,

        @NotBlank(message = "Informe o endereço de origem")
        @Size(max = 255, message = "O endereço de origem pode ter até 255 caracteres")
        String origemEndereco,

        @DecimalMin(value = "-90", message = "Latitude inválida")
        @DecimalMax(value = "90", message = "Latitude inválida")
        Double origemLatitude,

        @DecimalMin(value = "-180", message = "Longitude inválida")
        @DecimalMax(value = "180", message = "Longitude inválida")
        Double origemLongitude,

        @NotBlank(message = "Informe o endereço de destino")
        @Size(max = 255, message = "O endereço de destino pode ter até 255 caracteres")
        String destinoEndereco,

        @DecimalMin(value = "-90", message = "Latitude inválida")
        @DecimalMax(value = "90", message = "Latitude inválida")
        Double destinoLatitude,

        @DecimalMin(value = "-180", message = "Longitude inválida")
        @DecimalMax(value = "180", message = "Longitude inválida")
        Double destinoLongitude,

        @NotNull(message = "Informe a data agendada")
        @Future(message = "A data agendada deve estar no futuro")
        OffsetDateTime dataAgendada,

        /** Vazio equivale a falso. */
        Boolean precisaAjudante,

        /** Valor proposto pelo demandante. */
        @DecimalMin(value = "0.0", message = "O valor não pode ser negativo")
        @Digits(integer = 8, fraction = 2, message = "Valor inválido")
        BigDecimal valorAcordado) {

    private static final GeometryFactory GEOMETRIA = new GeometryFactory(new PrecisionModel(), 4326);

    public boolean origemIncompleta() {
        return (origemLatitude == null) != (origemLongitude == null);
    }

    public boolean destinoIncompleto() {
        return (destinoLatitude == null) != (destinoLongitude == null);
    }

    public void aplicarEm(Servico servico) {
        servico.setTipoCarga(tipoCarga.strip());
        servico.setDescricaoCarga(descricaoCarga);
        servico.setPesoKg(pesoKg);
        servico.setVolumeM3(volumeM3);
        servico.setOrigemEndereco(origemEndereco.strip());
        servico.setOrigemLocalizacao(ponto(origemLatitude, origemLongitude));
        servico.setDestinoEndereco(destinoEndereco.strip());
        servico.setDestinoLocalizacao(ponto(destinoLatitude, destinoLongitude));
        servico.setDataAgendada(dataAgendada);
        servico.setPrecisaAjudante(Boolean.TRUE.equals(precisaAjudante));
        servico.setValorAcordado(valorAcordado);
    }

    private static Point ponto(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            return null;
        }
        return GEOMETRIA.createPoint(new Coordinate(longitude, latitude));
    }
}
