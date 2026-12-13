package br.com.truckservices.controller;

import br.com.truckservices.dto.servico.ServicoResponse;
import br.com.truckservices.dto.servico.SolicitacaoRequest;
import br.com.truckservices.dto.servico.StatusRequest;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.model.enums.StatusServico;
import br.com.truckservices.service.ServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servicos")
@Tag(name = "Serviços", description = "Solicitações de transporte e andamento do serviço")
public class ServicoController {

    private final ServicoService servicoService;

    public ServicoController(ServicoService servicoService) {
        this.servicoService = servicoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Solicita um transporte a um veículo")
    public ServicoResponse solicitar(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody SolicitacaoRequest dados) {
        return servicoService.solicitar(idDe(token), dados);
    }

    @GetMapping
    @Operation(summary = "Lista os serviços do usuário logado, do mais novo para o mais antigo")
    public List<ServicoResponse> listar(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Filtra pelo status do serviço")
            @RequestParam(name = "status", required = false) StatusServico status,
            @Parameter(description = "DEMANDANTE: pedidos que fiz. MOTORISTA: serviços dos meus veículos")
            @RequestParam(name = "como", required = false) NomePapel como) {
        return servicoService.listar(idDe(token), status, como);
    }

    @GetMapping("/recebidas")
    @Operation(summary = "Lista as solicitações pendentes dos veículos do motorista logado")
    public List<ServicoResponse> listarRecebidas(@AuthenticationPrincipal Jwt token) {
        return servicoService.listarRecebidas(idDe(token));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhes de um serviço; só os participantes enxergam")
    public ServicoResponse consultar(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id) {
        return servicoService.consultar(idDe(token), id);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Muda o status: aceitar, recusar, iniciar, concluir ou cancelar")
    public ServicoResponse alterarStatus(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id, @Valid @RequestBody StatusRequest dados) {
        return servicoService.alterarStatus(idDe(token), id, dados.status());
    }

    private static Long idDe(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
