package br.com.truckservices.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import br.com.truckservices.model.*;
import br.com.truckservices.model.enums.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Testa os mapeamentos no banco local. Cada teste roda em uma transação
 * que é desfeita no final: nenhum registro permanece.
 */
@SpringBootTest
@Transactional
class MapeamentoRepositoriosTest {

    @Autowired PapelRepository papeis;
    @Autowired UsuarioRepository usuarios;
    @Autowired PerfilMotoristaRepository perfis;
    @Autowired VeiculoRepository veiculos;
    @Autowired FotoVeiculoRepository fotos;
    @Autowired ServicoRepository servicos;
    @Autowired MensagemRepository mensagens;
    @Autowired AvaliacaoRepository avaliacoes;
    @Autowired PagamentoRepository pagamentos;
    @Autowired EntityManager em;

    @Test
    void encontraOsTresPapeis() {
        for (NomePapel nome : NomePapel.values()) {
            assertThat(papeis.findByNome(nome)).as(nome.name()).isPresent();
        }
    }

    /** Lê o que já está no banco; falha se houver valor fora dos enums. */
    @Test
    void leOsRegistrosExistentes() {
        usuarios.findAll();
        perfis.findAll();
        veiculos.findAll();
        fotos.findAll();
        servicos.findAll();
        mensagens.findAll();
        avaliacoes.findAll();
        pagamentos.findAll();
    }

    @Test
    void gravaEConsultaUmFluxoCompleto() {
        Usuario motorista = novoUsuario("99999999901", "motorista.teste@exemplo.com", NomePapel.MOTORISTA);
        Usuario cliente = novoUsuario("99999999902", "cliente.teste@exemplo.com", NomePapel.DEMANDANTE);

        PerfilMotorista perfil = new PerfilMotorista(motorista);
        perfil.setEstado("BA");
        perfil.setBio("Perfil de teste");
        perfil.setLocalizacaoAtual(ponto(-38.3247, -12.6975));
        perfis.save(perfil);

        Veiculo veiculo = new Veiculo(motorista, "TST0A00", TipoVeiculo.BAU);
        veiculo.setAno((short) 2020);
        veiculo.setCapacidadeKg(new BigDecimal("1000.00"));
        veiculo.setCapacidadeM3(new BigDecimal("10.00"));
        veiculos.save(veiculo);
        fotos.save(new FotoVeiculo(veiculo, "https://exemplo.com/foto.jpg", true));

        Servico servico = new Servico(cliente, veiculo);
        servico.setOrigemLocalizacao(ponto(-38.3247, -12.6975));
        servico.setDataAgendada(OffsetDateTime.now().plusDays(1));
        servicos.save(servico);

        mensagens.save(new Mensagem(servico, cliente, "Olá"));
        avaliacoes.save(new Avaliacao(servico, cliente, motorista, (short) 5));
        pagamentos.save(new Pagamento(servico, new BigDecimal("100.00"), MetodoPagamento.PIX));

        // grava e limpa o cache para que as próximas leituras venham do banco
        em.flush();
        em.clear();

        Usuario lido = usuarios.findByEmail("motorista.teste@exemplo.com").orElseThrow();
        assertThat(lido.temPapel(NomePapel.MOTORISTA)).isTrue();
        assertThat(lido.getCpf()).isEqualTo("99999999901");
        assertThat(lido.getCriadoEm()).isNotNull();

        Point local = perfis.findById(motorista.getId()).orElseThrow().getLocalizacaoAtual();
        assertThat(local.getX()).isCloseTo(-38.3247, within(0.000001));

        List<String> tipos = Arrays.stream(TipoVeiculo.values()).map(Enum::name).toList();
        assertThat(veiculos.pesquisarProximos(-12.6975, -38.3247, 1000, tipos, BigDecimal.ZERO))
                .extracting(VeiculoRepository.VeiculoProximo::getVeiculoId)
                .contains(veiculo.getId());
        assertThat(veiculos.pesquisar(List.of(TipoVeiculo.values()), BigDecimal.ZERO))
                .extracting(Veiculo::getId)
                .contains(veiculo.getId());
        assertThat(fotos.findByVeiculoIdOrderByPrincipalDescIdAsc(veiculo.getId())).hasSize(1);

        assertThat(servicos.listarDoUsuario(cliente.getId())).hasSize(1);
        assertThat(servicos.buscarDoParticipante(servico.getId(), motorista.getId())).isPresent();
        assertThat(servicos.findByMotoristaIdAndStatusOrderByCriadoEmAsc(
                motorista.getId(), StatusServico.SOLICITADO)).hasSize(1);

        assertThat(servicos.atualizarStatus(servico.getId(), StatusServico.SOLICITADO,
                StatusServico.ACEITO, OffsetDateTime.now())).isEqualTo(1);
        // o status já mudou, então a segunda ação não tem efeito
        assertThat(servicos.atualizarStatus(servico.getId(), StatusServico.SOLICITADO,
                StatusServico.RECUSADO, OffsetDateTime.now())).isZero();

        assertThat(mensagens.findByServicoIdOrderByEnviadaEmAscIdAsc(servico.getId())).hasSize(1);
        assertThat(mensagens.marcarComoLidas(servico.getId(), motorista.getId())).isEqualTo(1);
        assertThat(avaliacoes.calcularMedia(motorista.getId())).isEqualTo(5.0);
        assertThat(avaliacoes.existsByServicoIdAndAvaliadorId(servico.getId(), cliente.getId())).isTrue();
        assertThat(pagamentos.findByServicoId(servico.getId())).isPresent();
    }

    private Usuario novoUsuario(String cpf, String email, NomePapel papel) {
        Usuario usuario = new Usuario("Usuário de teste", cpf, email, "hash-de-teste");
        usuario.adicionarPapel(papeis.findByNome(papel).orElseThrow());
        return usuarios.save(usuario);
    }

    private static Point ponto(double longitude, double latitude) {
        return new GeometryFactory(new PrecisionModel(), 4326)
                .createPoint(new Coordinate(longitude, latitude));
    }
}
