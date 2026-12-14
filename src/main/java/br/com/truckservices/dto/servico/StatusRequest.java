package br.com.truckservices.dto.servico;

import br.com.truckservices.model.enums.StatusServico;
import jakarta.validation.constraints.NotNull;

/** Novo status desejado. Quem pode pedir cada mudança está no fluxo de status do serviço. */
public record StatusRequest(
        @NotNull(message = "Informe o novo status") StatusServico status) {
}
