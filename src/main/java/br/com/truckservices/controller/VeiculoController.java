package br.com.truckservices.controller;

import br.com.truckservices.dto.veiculo.FotoVeiculoRequest;
import br.com.truckservices.dto.veiculo.FotoVeiculoResponse;
import br.com.truckservices.dto.veiculo.VeiculoAtivoRequest;
import br.com.truckservices.dto.veiculo.VeiculoRequest;
import br.com.truckservices.dto.veiculo.VeiculoResponse;
import br.com.truckservices.dto.veiculo.VeiculoResumoResponse;
import br.com.truckservices.model.enums.TipoVeiculo;
import br.com.truckservices.service.BuscaVeiculoService;
import br.com.truckservices.service.VeiculoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/veiculos")
@Tag(name = "Veículos", description = "Cadastro, fotos e busca de veículos")
public class VeiculoController {

    private final VeiculoService veiculoService;
    private final BuscaVeiculoService buscaService;

    public VeiculoController(VeiculoService veiculoService, BuscaVeiculoService buscaService) {
        this.veiculoService = veiculoService;
        this.buscaService = buscaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cadastra um veículo do motorista logado")
    public VeiculoResponse cadastrar(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody VeiculoRequest dados) {
        return veiculoService.cadastrar(idDe(token), dados);
    }

    @GetMapping("/meus")
    @Operation(summary = "Lista os veículos do motorista logado, ativos e inativos")
    public List<VeiculoResumoResponse> listarMeus(@AuthenticationPrincipal Jwt token) {
        return veiculoService.listarMeus(idDe(token));
    }

    @GetMapping
    @Operation(summary = "Busca veículos, com filtros e proximidade")
    public List<VeiculoResumoResponse> pesquisar(@AuthenticationPrincipal Jwt token,
            @Parameter(description = "Tipos desejados; repita o parâmetro para mais de um")
            @RequestParam(name = "tipo", required = false) List<TipoVeiculo> tipo,
            @Parameter(description = "Capacidade mínima em kg")
            @RequestParam(name = "capacidadeMin", required = false) BigDecimal capacidadeMin,
            @Parameter(description = "Latitude de quem busca; exige longitude")
            @RequestParam(name = "latitude", required = false) Double latitude,
            @Parameter(description = "Longitude de quem busca; exige latitude")
            @RequestParam(name = "longitude", required = false) Double longitude,
            @Parameter(description = "Raio em km, de 1 a 200 (padrão 20); só vale com coordenadas")
            @RequestParam(name = "raioKm", required = false) Double raioKm) {
        return buscaService.pesquisar(idDe(token), tipo, capacidadeMin, latitude, longitude, raioKm);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhes de um veículo, com fotos e dados públicos do motorista")
    public VeiculoResponse consultar(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id) {
        return veiculoService.consultar(idDe(token), id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza os dados de um veículo do motorista logado")
    public VeiculoResponse atualizar(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id, @Valid @RequestBody VeiculoRequest dados) {
        return veiculoService.atualizar(idDe(token), id, dados);
    }

    @PatchMapping("/{id}/ativo")
    @Operation(summary = "Ativa ou desativa um veículo")
    public VeiculoResponse alterarAtivo(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id, @Valid @RequestBody VeiculoAtivoRequest dados) {
        return veiculoService.alterarAtivo(idDe(token), id, dados.ativo());
    }

    @PostMapping("/{id}/fotos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Adiciona uma foto ao veículo, por endereço (URL)")
    public FotoVeiculoResponse adicionarFoto(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id, @Valid @RequestBody FotoVeiculoRequest dados) {
        return veiculoService.adicionarFoto(idDe(token), id, dados);
    }

    @GetMapping("/{id}/fotos")
    @Operation(summary = "Lista as fotos do veículo, a principal primeiro")
    public List<FotoVeiculoResponse> listarFotos(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id) {
        return veiculoService.listarFotos(idDe(token), id);
    }

    @DeleteMapping("/{id}/fotos/{fotoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove uma foto do veículo")
    public void removerFoto(@AuthenticationPrincipal Jwt token,
            @PathVariable("id") Long id, @PathVariable("fotoId") Long fotoId) {
        veiculoService.removerFoto(idDe(token), id, fotoId);
    }

    private static Long idDe(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
