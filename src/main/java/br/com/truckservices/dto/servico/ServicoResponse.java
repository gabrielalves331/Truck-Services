package br.com.truckservices.dto.servico;

import br.com.truckservices.model.Servico;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.model.enums.StatusServico;
import br.com.truckservices.model.enums.TipoVeiculo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.locationtech.jts.geom.Point;

/**
 * Serviço visto por um dos participantes. Não traz CPF, e-mail nem telefone de ninguém.
 * meuPapel e acoesPermitidas dependem de quem está consultando.
 */
public record ServicoResponse(
        Long id,
        StatusServico status,
        String tipoCarga,
        String descricaoCarga,
        BigDecimal pesoKg,
        BigDecimal volumeM3,
        Local origem,
        Local destino,
        OffsetDateTime dataAgendada,
        boolean precisaAjudante,
        BigDecimal valorAcordado,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm,
        Participante demandante,
        Participante motorista,
        VeiculoDoServico veiculo,
        NomePapel meuPapel,
        List<StatusServico> acoesPermitidas) {

    public record Local(String endereco, Double latitude, Double longitude) {
        static Local de(String endereco, Point ponto) {
            return new Local(endereco,
                    ponto == null ? null : ponto.getY(),
                    ponto == null ? null : ponto.getX());
        }
    }

    public record Participante(Long id, String nome, String fotoUrl) {
        static Participante de(Usuario usuario) {
            return new Participante(usuario.getId(), usuario.getNome(), usuario.getFotoUrl());
        }
    }

    public record VeiculoDoServico(Long id, String placa, TipoVeiculo tipo, String marca, String modelo) {
        static VeiculoDoServico de(Veiculo veiculo) {
            return new VeiculoDoServico(veiculo.getId(), veiculo.getPlaca(), veiculo.getTipo(),
                    veiculo.getMarca(), veiculo.getModelo());
        }
    }

    public static ServicoResponse de(Servico servico, boolean souMotorista, List<StatusServico> acoes) {
        return new ServicoResponse(
                servico.getId(),
                servico.getStatus(),
                servico.getTipoCarga(),
                servico.getDescricaoCarga(),
                servico.getPesoKg(),
                servico.getVolumeM3(),
                Local.de(servico.getOrigemEndereco(), servico.getOrigemLocalizacao()),
                Local.de(servico.getDestinoEndereco(), servico.getDestinoLocalizacao()),
                servico.getDataAgendada(),
                servico.isPrecisaAjudante(),
                servico.getValorAcordado(),
                servico.getCriadoEm(),
                servico.getAtualizadoEm(),
                Participante.de(servico.getDemandante()),
                Participante.de(servico.getMotorista()),
                VeiculoDoServico.de(servico.getVeiculo()),
                souMotorista ? NomePapel.MOTORISTA : NomePapel.DEMANDANTE,
                acoes);
    }
}
