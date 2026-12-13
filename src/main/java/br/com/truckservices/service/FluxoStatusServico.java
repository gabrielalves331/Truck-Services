package br.com.truckservices.service;

import br.com.truckservices.model.enums.StatusServico;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluxo de status de um serviço: quais mudanças existem e quem pode fazê-las.
 * RECUSADO, CANCELADO e CONCLUIDO são finais.
 */
final class FluxoStatusServico {

    private enum Quem { MOTORISTA, DEMANDANTE, AMBOS }

    private static final Map<StatusServico, Map<StatusServico, Quem>> FLUXO = new LinkedHashMap<>();

    static {
        Map<StatusServico, Quem> solicitado = new LinkedHashMap<>();
        solicitado.put(StatusServico.ACEITO, Quem.MOTORISTA);
        solicitado.put(StatusServico.RECUSADO, Quem.MOTORISTA);
        solicitado.put(StatusServico.CANCELADO, Quem.DEMANDANTE);
        FLUXO.put(StatusServico.SOLICITADO, solicitado);

        Map<StatusServico, Quem> aceito = new LinkedHashMap<>();
        aceito.put(StatusServico.EM_ANDAMENTO, Quem.MOTORISTA);
        aceito.put(StatusServico.CANCELADO, Quem.AMBOS);
        FLUXO.put(StatusServico.ACEITO, aceito);

        Map<StatusServico, Quem> emAndamento = new LinkedHashMap<>();
        emAndamento.put(StatusServico.CONCLUIDO, Quem.MOTORISTA);
        FLUXO.put(StatusServico.EM_ANDAMENTO, emAndamento);
    }

    private FluxoStatusServico() {
    }

    /** A mudança existe no fluxo, para qualquer pessoa? */
    static boolean existe(StatusServico de, StatusServico para) {
        return FLUXO.getOrDefault(de, Map.of()).containsKey(para);
    }

    /** Esta pessoa (motorista ou demandante do serviço) pode fazer a mudança? */
    static boolean permitido(StatusServico de, StatusServico para, boolean souMotorista) {
        Quem quem = FLUXO.getOrDefault(de, Map.of()).get(para);
        if (quem == null) {
            return false;
        }
        return quem == Quem.AMBOS
                || (souMotorista ? quem == Quem.MOTORISTA : quem == Quem.DEMANDANTE);
    }

    /** Status que esta pessoa pode escolher agora, na ordem do fluxo. */
    static List<StatusServico> acoes(StatusServico de, boolean souMotorista) {
        return FLUXO.getOrDefault(de, Map.of()).keySet().stream()
                .filter(para -> permitido(de, para, souMotorista))
                .toList();
    }

    static String motivoDaNegacao(StatusServico de, StatusServico para, boolean souMotorista) {
        if (souMotorista && de == StatusServico.SOLICITADO && para == StatusServico.CANCELADO) {
            return "O motorista não cancela uma solicitação pendente. Use a opção de recusar.";
        }
        return souMotorista
                ? "Apenas o demandante pode fazer esta mudança."
                : "Apenas o motorista do serviço pode fazer esta mudança.";
    }
}
