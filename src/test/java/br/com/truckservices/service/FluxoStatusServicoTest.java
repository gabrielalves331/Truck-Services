package br.com.truckservices.service;

import static br.com.truckservices.model.enums.StatusServico.ACEITO;
import static br.com.truckservices.model.enums.StatusServico.CANCELADO;
import static br.com.truckservices.model.enums.StatusServico.CONCLUIDO;
import static br.com.truckservices.model.enums.StatusServico.EM_ANDAMENTO;
import static br.com.truckservices.model.enums.StatusServico.RECUSADO;
import static br.com.truckservices.model.enums.StatusServico.SOLICITADO;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.truckservices.model.enums.StatusServico;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Confere o fluxo de status inteiro, sem Spring nem banco. */
class FluxoStatusServicoTest {

    private static final boolean MOTORISTA = true;
    private static final boolean DEMANDANTE = false;

    @Test
    void motoristaConduzOServico() {
        assertThat(FluxoStatusServico.acoes(SOLICITADO, MOTORISTA)).containsExactly(ACEITO, RECUSADO);
        assertThat(FluxoStatusServico.acoes(ACEITO, MOTORISTA)).containsExactly(EM_ANDAMENTO, CANCELADO);
        assertThat(FluxoStatusServico.acoes(EM_ANDAMENTO, MOTORISTA)).containsExactly(CONCLUIDO);
    }

    @Test
    void demandanteSoCancelaEAntesDoInicio() {
        assertThat(FluxoStatusServico.acoes(SOLICITADO, DEMANDANTE)).containsExactly(CANCELADO);
        assertThat(FluxoStatusServico.acoes(ACEITO, DEMANDANTE)).containsExactly(CANCELADO);
        assertThat(FluxoStatusServico.acoes(EM_ANDAMENTO, DEMANDANTE)).isEmpty();
    }

    @Test
    void motoristaNaoCancelaUmaSolicitacaoPendente() {
        // a mudança existe (para o demandante), mas o motorista deve recusar
        assertThat(FluxoStatusServico.existe(SOLICITADO, CANCELADO)).isTrue();
        assertThat(FluxoStatusServico.permitido(SOLICITADO, CANCELADO, MOTORISTA)).isFalse();
        assertThat(FluxoStatusServico.permitido(SOLICITADO, CANCELADO, DEMANDANTE)).isTrue();
        assertThat(FluxoStatusServico.motivoDaNegacao(SOLICITADO, CANCELADO, MOTORISTA)).contains("recusar");
    }

    @Test
    void ninguemCancelaUmServicoEmAndamento() {
        assertThat(FluxoStatusServico.existe(EM_ANDAMENTO, CANCELADO)).isFalse();
        assertThat(FluxoStatusServico.permitido(EM_ANDAMENTO, CANCELADO, MOTORISTA)).isFalse();
        assertThat(FluxoStatusServico.permitido(EM_ANDAMENTO, CANCELADO, DEMANDANTE)).isFalse();
    }

    @Test
    void demandanteNaoFazOQueECompetenciaDoMotorista() {
        assertThat(FluxoStatusServico.permitido(SOLICITADO, ACEITO, DEMANDANTE)).isFalse();
        assertThat(FluxoStatusServico.permitido(SOLICITADO, RECUSADO, DEMANDANTE)).isFalse();
        assertThat(FluxoStatusServico.permitido(ACEITO, EM_ANDAMENTO, DEMANDANTE)).isFalse();
        assertThat(FluxoStatusServico.permitido(EM_ANDAMENTO, CONCLUIDO, DEMANDANTE)).isFalse();
        assertThat(FluxoStatusServico.motivoDaNegacao(SOLICITADO, ACEITO, DEMANDANTE)).contains("motorista");
    }

    @Test
    void estadosFinaisNaoTemSaida() {
        for (StatusServico final_ : Set.of(RECUSADO, CONCLUIDO, CANCELADO)) {
            assertThat(FluxoStatusServico.acoes(final_, MOTORISTA)).as(final_.name()).isEmpty();
            assertThat(FluxoStatusServico.acoes(final_, DEMANDANTE)).as(final_.name()).isEmpty();
            for (StatusServico para : StatusServico.values()) {
                assertThat(FluxoStatusServico.existe(final_, para)).as(final_ + " -> " + para).isFalse();
            }
        }
    }

    @Test
    void soExistemAsSeisMudancasDoFluxo() {
        Set<String> esperadas = Set.of("SOLICITADO>ACEITO", "SOLICITADO>RECUSADO", "SOLICITADO>CANCELADO",
                "ACEITO>EM_ANDAMENTO", "ACEITO>CANCELADO", "EM_ANDAMENTO>CONCLUIDO");
        for (StatusServico de : StatusServico.values()) {
            for (StatusServico para : StatusServico.values()) {
                assertThat(FluxoStatusServico.existe(de, para))
                        .as(de + " -> " + para)
                        .isEqualTo(esperadas.contains(de + ">" + para));
            }
        }
    }
}
