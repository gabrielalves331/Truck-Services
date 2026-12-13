package br.com.truckservices.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.truckservices.dto.servico.ServicoResponse;
import br.com.truckservices.dto.servico.SolicitacaoRequest;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.Papel;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Servico;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.model.enums.StatusServico;
import br.com.truckservices.model.enums.TipoVeiculo;
import br.com.truckservices.repository.PerfilMotoristaRepository;
import br.com.truckservices.repository.ServicoRepository;
import br.com.truckservices.repository.UsuarioRepository;
import br.com.truckservices.repository.VeiculoRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** Regras do ServicoService com repositórios simulados, sem Spring nem banco. */
class ServicoServiceTest {

    private ServicoRepository servicos;
    private UsuarioRepository usuarios;
    private VeiculoRepository veiculos;
    private PerfilMotoristaRepository perfis;
    private ServicoService service;

    private Usuario cliente;
    private Usuario motorista;
    private Veiculo veiculo;
    private PerfilMotorista perfil;

    @BeforeEach
    void preparar() throws Exception {
        servicos = mock(ServicoRepository.class);
        usuarios = mock(UsuarioRepository.class);
        veiculos = mock(VeiculoRepository.class);
        perfis = mock(PerfilMotoristaRepository.class);
        service = new ServicoService(servicos, usuarios, veiculos, perfis);

        cliente = usuario(1L, "Cliente", NomePapel.DEMANDANTE);
        motorista = usuario(2L, "Motorista", NomePapel.MOTORISTA);
        veiculo = new Veiculo(motorista, "TST1A01", TipoVeiculo.BAU);
        definir(veiculo, "id", 10L);
        veiculo.setCapacidadeKg(new BigDecimal("5000.00"));
        veiculo.setCapacidadeM3(new BigDecimal("10.50"));
        perfil = new PerfilMotorista(motorista);
        definir(perfil, "usuarioId", 2L);

        when(usuarios.findById(1L)).thenReturn(Optional.of(cliente));
        when(usuarios.findById(2L)).thenReturn(Optional.of(motorista));
        when(veiculos.findById(10L)).thenReturn(Optional.of(veiculo));
        when(perfis.findById(2L)).thenReturn(Optional.of(perfil));
        when(servicos.save(any(Servico.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    @Test
    void criaOServicoComOMotoristaDoVeiculoEStatusSolicitado() {
        ServicoResponse resposta = service.solicitar(1L, pedido(10L, "1800", "9"));

        assertThat(resposta.status()).isEqualTo(StatusServico.SOLICITADO);
        assertThat(resposta.meuPapel()).isEqualTo(NomePapel.DEMANDANTE);
        assertThat(resposta.motorista().id()).isEqualTo(2L);
        assertThat(resposta.demandante().id()).isEqualTo(1L);
        assertThat(resposta.veiculo().placa()).isEqualTo("TST1A01");
        assertThat(resposta.origem().latitude()).isEqualTo(-12.9714);
        assertThat(resposta.acoesPermitidas()).containsExactly(StatusServico.CANCELADO);
        verify(servicos).save(any(Servico.class));
    }

    @Test
    void apenasDemandanteSolicita() {
        assertThatThrownBy(() -> service.solicitar(2L, pedido(10L, "1", "1")))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(servicos, never()).save(any(Servico.class));
    }

    @Test
    void veiculoInexistenteRecebe404() {
        assertThatThrownBy(() -> service.solicitar(1L, pedido(99L, "1", "1")))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void naoContrataOProprioVeiculo() throws Exception {
        Usuario ambos = usuario(3L, "Ambos", NomePapel.DEMANDANTE);
        ambos.adicionarPapel(new Papel(NomePapel.MOTORISTA));
        Veiculo dele = new Veiculo(ambos, "TST2B02", TipoVeiculo.PICKUP);
        definir(dele, "id", 11L);
        when(usuarios.findById(3L)).thenReturn(Optional.of(ambos));
        when(veiculos.findById(11L)).thenReturn(Optional.of(dele));

        assertThatThrownBy(() -> service.solicitar(3L, pedido(11L, "1", "1")))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void veiculoInativoMotoristaInativoEMotoristaIndisponivelRecebem409() {
        veiculo.setAtivo(false);
        assertConflito(() -> service.solicitar(1L, pedido(10L, "1", "1")));

        veiculo.setAtivo(true);
        motorista.setAtivo(false);
        assertConflito(() -> service.solicitar(1L, pedido(10L, "1", "1")));

        motorista.setAtivo(true);
        perfil.setDisponivel(false);
        assertConflito(() -> service.solicitar(1L, pedido(10L, "1", "1")));

        perfil.setDisponivel(true);
        when(perfis.findById(2L)).thenReturn(Optional.empty());
        assertConflito(() -> service.solicitar(1L, pedido(10L, "1", "1")));
        verify(servicos, never()).save(any(Servico.class));
    }

    @Test
    void cargaAcimaDaCapacidadeERecusadaMasOLimiteExatoPassa() {
        assertThatThrownBy(() -> service.solicitar(1L, pedido(10L, "5000.01", "9")))
                .isInstanceOfSatisfying(NegocioException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("5000 kg");
                });
        assertThatThrownBy(() -> service.solicitar(1L, pedido(10L, "1000", "10.51")))
                .isInstanceOfSatisfying(NegocioException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getMessage()).contains("10.5");
                });
        assertThat(service.solicitar(1L, pedido(10L, "5000.00", "10.50")).status())
                .isEqualTo(StatusServico.SOLICITADO);
    }

    @Test
    void semCapacidadeCadastradaNaoHaComparacao() {
        veiculo.setCapacidadeKg(null);
        veiculo.setCapacidadeM3(null);

        assertThat(service.solicitar(1L, pedido(10L, "99999", "999")).status())
                .isEqualTo(StatusServico.SOLICITADO);
    }

    @Test
    void coordenadasPrecisamVirEmPar() {
        SolicitacaoRequest semLongitude = new SolicitacaoRequest(10L, "Carga", null, null, null,
                "Origem", -12.9, null, "Destino", null, null, futuro(), null, null);

        assertThatThrownBy(() -> service.solicitar(1L, semLongitude))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void recebidasTrazSomenteSolicitacoesDosVeiculosDoMotorista() throws Exception {
        Servico dele = servico(100L, cliente, veiculo);
        Usuario outro = usuario(5L, "Outro", NomePapel.MOTORISTA);
        Veiculo veiculoDeOutro = new Veiculo(outro, "TST3C03", TipoVeiculo.BAU);
        definir(veiculoDeOutro, "id", 12L);
        // dado inconsistente: serviço do motorista 2 apontando para veículo de outra pessoa
        Servico inconsistente = servico(101L, cliente, veiculo);
        definir(inconsistente, "veiculo", veiculoDeOutro);
        when(servicos.findByMotoristaIdAndStatusOrderByCriadoEmAsc(2L, StatusServico.SOLICITADO))
                .thenReturn(List.of(dele, inconsistente));

        List<ServicoResponse> recebidas = service.listarRecebidas(2L);

        assertThat(recebidas).extracting(ServicoResponse::id).containsExactly(100L);
        assertThat(recebidas.get(0).meuPapel()).isEqualTo(NomePapel.MOTORISTA);
        assertThat(recebidas.get(0).acoesPermitidas())
                .containsExactly(StatusServico.ACEITO, StatusServico.RECUSADO);
    }

    @Test
    void listaAplicaOsFiltrosDeStatusEPapel() throws Exception {
        Servico pedido1 = servico(100L, cliente, veiculo);
        Servico pedido2 = servico(101L, cliente, veiculo);
        definir(pedido2, "status", StatusServico.ACEITO);
        when(servicos.listarDoUsuario(1L)).thenReturn(List.of(pedido2, pedido1));

        assertThat(service.listar(1L, null, null)).extracting(ServicoResponse::id).containsExactly(101L, 100L);
        assertThat(service.listar(1L, StatusServico.ACEITO, null)).extracting(ServicoResponse::id).containsExactly(101L);
        assertThat(service.listar(1L, null, NomePapel.DEMANDANTE)).hasSize(2);
        assertThat(service.listar(1L, null, NomePapel.MOTORISTA)).isEmpty();
        assertThatThrownBy(() -> service.listar(1L, null, NomePapel.AJUDANTE))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void consultaDeQuemNaoParticipaRecebe404() {
        when(servicos.buscarDoParticipante(100L, 9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consultar(9L, 100L))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ---- mudança de status ----

    @Test
    void motoristaAceitaESegueOFluxo() throws Exception {
        Servico antes = servico(100L, cliente, veiculo);
        Servico depois = servico(100L, cliente, veiculo);
        definir(depois, "status", StatusServico.ACEITO);
        when(servicos.buscarDoParticipante(100L, 2L)).thenReturn(Optional.of(antes)).thenReturn(Optional.of(depois));
        when(servicos.atualizarStatus(eq(100L), eq(StatusServico.SOLICITADO), eq(StatusServico.ACEITO),
                any(OffsetDateTime.class))).thenReturn(1);

        ServicoResponse resposta = service.alterarStatus(2L, 100L, StatusServico.ACEITO);

        assertThat(resposta.status()).isEqualTo(StatusServico.ACEITO);
        assertThat(resposta.meuPapel()).isEqualTo(NomePapel.MOTORISTA);
        assertThat(resposta.acoesPermitidas())
                .containsExactly(StatusServico.EM_ANDAMENTO, StatusServico.CANCELADO);
    }

    @Test
    void demandanteCancelaUmaSolicitacaoPendente() throws Exception {
        Servico antes = servico(100L, cliente, veiculo);
        Servico depois = servico(100L, cliente, veiculo);
        definir(depois, "status", StatusServico.CANCELADO);
        when(servicos.buscarDoParticipante(100L, 1L)).thenReturn(Optional.of(antes)).thenReturn(Optional.of(depois));
        when(servicos.atualizarStatus(eq(100L), eq(StatusServico.SOLICITADO), eq(StatusServico.CANCELADO),
                any(OffsetDateTime.class))).thenReturn(1);

        ServicoResponse resposta = service.alterarStatus(1L, 100L, StatusServico.CANCELADO);

        assertThat(resposta.status()).isEqualTo(StatusServico.CANCELADO);
        assertThat(resposta.acoesPermitidas()).isEmpty();
    }

    @Test
    void mudancaFeitaPorOutraPessoaNoMeioDoCaminhoRecebe409() throws Exception {
        Servico servico = servico(100L, cliente, veiculo);
        when(servicos.buscarDoParticipante(100L, 2L)).thenReturn(Optional.of(servico));
        // o UPDATE condicional não encontrou mais o status lido: alguém chegou primeiro
        when(servicos.atualizarStatus(eq(100L), eq(StatusServico.SOLICITADO), eq(StatusServico.ACEITO),
                any(OffsetDateTime.class))).thenReturn(0);

        assertThatThrownBy(() -> service.alterarStatus(2L, 100L, StatusServico.ACEITO))
                .isInstanceOfSatisfying(NegocioException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(e.getMessage()).contains("outra pessoa");
                });
    }

    @Test
    void demandanteNaoFazOQueECompetenciaDoMotorista() throws Exception {
        when(servicos.buscarDoParticipante(100L, 1L))
                .thenReturn(Optional.of(servico(100L, cliente, veiculo)));

        assertThatThrownBy(() -> service.alterarStatus(1L, 100L, StatusServico.ACEITO))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(servicos, never()).atualizarStatus(any(), any(), any(), any());
    }

    @Test
    void motoristaNaoCancelaUmaSolicitacaoPendenteMasPodeRecusar() throws Exception {
        when(servicos.buscarDoParticipante(100L, 2L))
                .thenReturn(Optional.of(servico(100L, cliente, veiculo)));

        assertThatThrownBy(() -> service.alterarStatus(2L, 100L, StatusServico.CANCELADO))
                .isInstanceOfSatisfying(NegocioException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(e.getMessage()).contains("recusar");
                });
        verify(servicos, never()).atualizarStatus(any(), any(), any(), any());
    }

    @Test
    void ninguemCancelaUmServicoEmAndamento() throws Exception {
        Servico emAndamento = servico(100L, cliente, veiculo);
        definir(emAndamento, "status", StatusServico.EM_ANDAMENTO);
        when(servicos.buscarDoParticipante(100L, 1L)).thenReturn(Optional.of(emAndamento));
        when(servicos.buscarDoParticipante(100L, 2L)).thenReturn(Optional.of(emAndamento));

        for (Long quem : List.of(1L, 2L)) {
            assertThatThrownBy(() -> service.alterarStatus(quem, 100L, StatusServico.CANCELADO))
                    .isInstanceOfSatisfying(NegocioException.class,
                            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        }
        verify(servicos, never()).atualizarStatus(any(), any(), any(), any());
    }

    @Test
    void estadosFinaisEMudancasForaDoFluxoRecebem409() throws Exception {
        Servico concluido = servico(100L, cliente, veiculo);
        definir(concluido, "status", StatusServico.CONCLUIDO);
        when(servicos.buscarDoParticipante(100L, 2L)).thenReturn(Optional.of(concluido));
        for (StatusServico novo : StatusServico.values()) {
            assertThatThrownBy(() -> service.alterarStatus(2L, 100L, novo))
                    .isInstanceOfSatisfying(NegocioException.class,
                            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        }

        Servico solicitado = servico(101L, cliente, veiculo);
        when(servicos.buscarDoParticipante(101L, 2L)).thenReturn(Optional.of(solicitado));
        for (StatusServico novo : List.of(StatusServico.SOLICITADO, StatusServico.EM_ANDAMENTO,
                StatusServico.CONCLUIDO)) {
            assertThatThrownBy(() -> service.alterarStatus(2L, 101L, novo))
                    .isInstanceOfSatisfying(NegocioException.class,
                            e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        }
        verify(servicos, never()).atualizarStatus(any(), any(), any(), any());
    }

    @Test
    void quemNaoParticipaNaoMudaOStatus() {
        when(servicos.buscarDoParticipante(100L, 9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.alterarStatus(9L, 100L, StatusServico.ACEITO))
                .isInstanceOfSatisfying(NegocioException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(servicos, never()).atualizarStatus(any(), any(), any(), any());
    }

    // ---- apoio ----

    private static void assertConflito(org.assertj.core.api.ThrowableAssert.ThrowingCallable acao) {
        assertThatThrownBy(acao).isInstanceOfSatisfying(NegocioException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    private static OffsetDateTime futuro() {
        return OffsetDateTime.now().plusDays(3);
    }

    private static SolicitacaoRequest pedido(Long veiculoId, String peso, String volume) {
        return new SolicitacaoRequest(veiculoId, "Mudança", "Apartamento",
                new BigDecimal(peso), new BigDecimal(volume),
                "Rua A, 10", -12.9714, -38.5014, "Rua B, 20", -12.6975, -38.3247,
                futuro(), true, new BigDecimal("650.00"));
    }

    private Servico servico(Long id, Usuario demandante, Veiculo doVeiculo) throws Exception {
        Servico servico = new Servico(demandante, doVeiculo);
        definir(servico, "id", id);
        servico.setOrigemEndereco("Origem");
        servico.setDestinoEndereco("Destino");
        return servico;
    }

    private static Usuario usuario(Long id, String nome, NomePapel papel) throws Exception {
        Usuario usuario = new Usuario(nome, "0000000000" + id, nome + "@t.local", "hash");
        definir(usuario, "id", id);
        usuario.adicionarPapel(new Papel(papel));
        return usuario;
    }

    private static void definir(Object objeto, String campo, Object valor) throws Exception {
        Field f = objeto.getClass().getDeclaredField(campo);
        f.setAccessible(true);
        f.set(objeto, valor);
    }
}
