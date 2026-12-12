package br.com.truckservices.service;

import br.com.truckservices.dto.veiculo.FotoVeiculoRequest;
import br.com.truckservices.dto.veiculo.FotoVeiculoResponse;
import br.com.truckservices.dto.veiculo.MotoristaPublicoResponse;
import br.com.truckservices.dto.veiculo.VeiculoRequest;
import br.com.truckservices.dto.veiculo.VeiculoResponse;
import br.com.truckservices.dto.veiculo.VeiculoResumoResponse;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.FotoVeiculo;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.repository.FotoVeiculoRepository;
import br.com.truckservices.repository.PerfilMotoristaRepository;
import br.com.truckservices.repository.UsuarioRepository;
import br.com.truckservices.repository.VeiculoRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro e manutenção de veículos e fotos. O dono vem sempre do token. */
@Service
public class VeiculoService {

    static final int MAXIMO_DE_FOTOS = 10;

    private final VeiculoRepository veiculos;
    private final FotoVeiculoRepository fotos;
    private final UsuarioRepository usuarios;
    private final PerfilMotoristaRepository perfis;

    public VeiculoService(VeiculoRepository veiculos, FotoVeiculoRepository fotos,
            UsuarioRepository usuarios, PerfilMotoristaRepository perfis) {
        this.veiculos = veiculos;
        this.fotos = fotos;
        this.usuarios = usuarios;
        this.perfis = perfis;
    }

    @Transactional
    public VeiculoResponse cadastrar(Long motoristaId, VeiculoRequest dados) {
        Usuario dono = usuarios.findById(motoristaId)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> NegocioException.naoAutenticado("Conta indisponível."));
        if (!dono.temPapel(NomePapel.MOTORISTA)) {
            throw NegocioException.proibido("Apenas motoristas cadastram veículos.");
        }
        if (veiculos.existsByPlaca(dados.placa())) {
            throw NegocioException.conflito("Já existe um veículo com esta placa.");
        }
        Veiculo veiculo = new Veiculo(dono, dados.placa(), dados.tipo());
        dados.aplicarEm(veiculo);
        veiculos.save(veiculo);
        return detalhes(veiculo);
    }

    @Transactional(readOnly = true)
    public List<VeiculoResumoResponse> listarMeus(Long motoristaId) {
        return resumir(veiculos.findByProprietarioIdOrderByCriadoEmDesc(motoristaId), Map.of(), false);
    }

    /** Veículo inativo só é visto pelo dono; para os demais, ele não existe. */
    @Transactional(readOnly = true)
    public VeiculoResponse consultar(Long usuarioId, Long veiculoId) {
        return detalhes(buscarVisivel(usuarioId, veiculoId));
    }

    @Transactional
    public VeiculoResponse atualizar(Long usuarioId, Long veiculoId, VeiculoRequest dados) {
        Veiculo veiculo = buscarDoDono(usuarioId, veiculoId);
        if (veiculos.existsByPlacaAndIdNot(dados.placa(), veiculoId)) {
            throw NegocioException.conflito("Já existe um veículo com esta placa.");
        }
        dados.aplicarEm(veiculo);
        return detalhes(veiculo);
    }

    @Transactional
    public VeiculoResponse alterarAtivo(Long usuarioId, Long veiculoId, boolean ativo) {
        Veiculo veiculo = buscarDoDono(usuarioId, veiculoId);
        veiculo.setAtivo(ativo);
        return detalhes(veiculo);
    }

    @Transactional
    public FotoVeiculoResponse adicionarFoto(Long usuarioId, Long veiculoId, FotoVeiculoRequest dados) {
        Veiculo veiculo = buscarDoDono(usuarioId, veiculoId);
        if (fotos.countByVeiculoId(veiculoId) >= MAXIMO_DE_FOTOS) {
            throw NegocioException.conflito("Cada veículo pode ter até " + MAXIMO_DE_FOTOS + " fotos.");
        }
        boolean semPrincipal = !fotos.existsByVeiculoIdAndPrincipalTrue(veiculoId);
        boolean principal = semPrincipal || Boolean.TRUE.equals(dados.principal());
        if (principal && !semPrincipal) {
            // o banco aceita só uma principal por veículo: a antiga é gravada antes da nova
            fotos.findByVeiculoIdAndPrincipalTrue(veiculoId).ifPresent(antiga -> {
                antiga.setPrincipal(false);
                fotos.saveAndFlush(antiga);
            });
        }
        return FotoVeiculoResponse.de(fotos.save(new FotoVeiculo(veiculo, dados.url(), principal)));
    }

    @Transactional(readOnly = true)
    public List<FotoVeiculoResponse> listarFotos(Long usuarioId, Long veiculoId) {
        buscarVisivel(usuarioId, veiculoId);
        return fotos.findByVeiculoIdOrderByPrincipalDescIdAsc(veiculoId).stream()
                .map(FotoVeiculoResponse::de)
                .toList();
    }

    @Transactional
    public void removerFoto(Long usuarioId, Long veiculoId, Long fotoId) {
        buscarDoDono(usuarioId, veiculoId);
        FotoVeiculo foto = fotos.findByIdAndVeiculoId(fotoId, veiculoId)
                .orElseThrow(() -> NegocioException.naoEncontrado("Foto não encontrada."));
        boolean eraPrincipal = foto.isPrincipal();
        fotos.delete(foto);
        fotos.flush();
        if (eraPrincipal) {
            // sem foto principal, a primeira que sobrou assume o lugar
            fotos.findByVeiculoIdOrderByPrincipalDescIdAsc(veiculoId).stream()
                    .findFirst()
                    .ifPresent(proxima -> proxima.setPrincipal(true));
        }
    }

    /**
     * Monta itens de lista carregando fotos de capa e motoristas em lote,
     * sem uma consulta por veículo. Também usado pela busca.
     */
    List<VeiculoResumoResponse> resumir(List<Veiculo> lista, Map<Long, Double> distanciasKm,
            boolean comMotorista) {
        if (lista.isEmpty()) {
            return List.of();
        }
        List<Long> ids = lista.stream().map(Veiculo::getId).toList();
        Map<Long, String> capas = new HashMap<>();
        for (FotoVeiculo foto : fotos.findByVeiculoIdInAndPrincipalTrue(ids)) {
            capas.put(foto.getVeiculo().getId(), foto.getUrl());
        }
        Map<Long, PerfilMotorista> perfisDosDonos = new HashMap<>();
        if (comMotorista) {
            Set<Long> donos = lista.stream()
                    .map(veiculo -> veiculo.getProprietario().getId())
                    .collect(Collectors.toSet());
            for (PerfilMotorista perfil : perfis.findAllById(donos)) {
                perfisDosDonos.put(perfil.getUsuarioId(), perfil);
            }
        }
        return lista.stream()
                .map(veiculo -> VeiculoResumoResponse.de(veiculo,
                        capas.get(veiculo.getId()),
                        distanciasKm.get(veiculo.getId()),
                        comMotorista ? motorista(veiculo.getProprietario(), perfisDosDonos) : null))
                .toList();
    }

    private VeiculoResponse detalhes(Veiculo veiculo) {
        List<FotoVeiculoResponse> listaDeFotos = fotos
                .findByVeiculoIdOrderByPrincipalDescIdAsc(veiculo.getId()).stream()
                .map(FotoVeiculoResponse::de)
                .toList();
        Usuario dono = veiculo.getProprietario();
        PerfilMotorista perfil = perfis.findById(dono.getId()).orElse(null);
        return VeiculoResponse.de(veiculo, listaDeFotos, MotoristaPublicoResponse.de(dono, perfil));
    }

    private static MotoristaPublicoResponse motorista(Usuario dono, Map<Long, PerfilMotorista> perfis) {
        return MotoristaPublicoResponse.de(dono, perfis.get(dono.getId()));
    }

    private Veiculo buscarVisivel(Long usuarioId, Long veiculoId) {
        Veiculo veiculo = veiculos.findById(veiculoId)
                .orElseThrow(() -> NegocioException.naoEncontrado("Veículo não encontrado."));
        boolean dono = veiculo.getProprietario().getId().equals(usuarioId);
        if (!veiculo.isAtivo() && !dono) {
            throw NegocioException.naoEncontrado("Veículo não encontrado.");
        }
        return veiculo;
    }

    private Veiculo buscarDoDono(Long usuarioId, Long veiculoId) {
        Veiculo veiculo = veiculos.findById(veiculoId)
                .orElseThrow(() -> NegocioException.naoEncontrado("Veículo não encontrado."));
        if (!veiculo.getProprietario().getId().equals(usuarioId)) {
            throw NegocioException.proibido("Este veículo pertence a outro motorista.");
        }
        return veiculo;
    }
}
