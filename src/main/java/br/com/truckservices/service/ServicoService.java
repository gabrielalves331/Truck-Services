package br.com.truckservices.service;

import br.com.truckservices.dto.servico.ServicoResponse;
import br.com.truckservices.dto.servico.SolicitacaoRequest;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Servico;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.Veiculo;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.model.enums.StatusServico;
import br.com.truckservices.repository.PerfilMotoristaRepository;
import br.com.truckservices.repository.ServicoRepository;
import br.com.truckservices.repository.UsuarioRepository;
import br.com.truckservices.repository.VeiculoRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Solicitações de transporte. O id do usuário vem sempre do token, e o motorista
 * de um serviço é sempre o dono do veículo escolhido.
 */
@Service
public class ServicoService {

    private final ServicoRepository servicos;
    private final UsuarioRepository usuarios;
    private final VeiculoRepository veiculos;
    private final PerfilMotoristaRepository perfis;

    public ServicoService(ServicoRepository servicos, UsuarioRepository usuarios,
            VeiculoRepository veiculos, PerfilMotoristaRepository perfis) {
        this.servicos = servicos;
        this.usuarios = usuarios;
        this.veiculos = veiculos;
        this.perfis = perfis;
    }

    @Transactional
    public ServicoResponse solicitar(Long demandanteId, SolicitacaoRequest dados) {
        Usuario demandante = usuarios.findById(demandanteId)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> NegocioException.naoAutenticado("Conta indisponível."));
        if (!demandante.temPapel(NomePapel.DEMANDANTE)) {
            throw NegocioException.proibido("Apenas demandantes solicitam transportes.");
        }
        if (dados.origemIncompleta() || dados.destinoIncompleto()) {
            throw NegocioException.invalido("Informe latitude e longitude juntas.");
        }

        Veiculo veiculo = veiculos.findById(dados.veiculoId())
                .orElseThrow(() -> NegocioException.naoEncontrado("Veículo não encontrado."));
        Usuario motorista = veiculo.getProprietario();
        if (motorista.getId().equals(demandanteId)) {
            throw NegocioException.invalido("Você não pode contratar o seu próprio veículo.");
        }
        if (!veiculo.isAtivo() || !motorista.isAtivo()) {
            throw NegocioException.conflito("Este veículo não está disponível no momento.");
        }
        PerfilMotorista perfil = perfis.findById(motorista.getId()).orElse(null);
        if (perfil == null || !perfil.isDisponivel()) {
            throw NegocioException.conflito("O motorista não está disponível no momento.");
        }
        validarCapacidade(dados, veiculo);

        Servico servico = new Servico(demandante, veiculo);
        dados.aplicarEm(servico);
        servicos.save(servico);
        return resposta(servico, demandanteId);
    }

    /** Serviços em que o usuário é demandante ou motorista, do mais novo para o mais antigo. */
    @Transactional(readOnly = true)
    public List<ServicoResponse> listar(Long usuarioId, StatusServico status, NomePapel como) {
        if (como == NomePapel.AJUDANTE) {
            throw NegocioException.invalido("Use como=DEMANDANTE ou como=MOTORISTA.");
        }
        return servicos.listarDoUsuario(usuarioId).stream()
                .filter(servico -> status == null || servico.getStatus() == status)
                .filter(servico -> como == null
                        || (como == NomePapel.MOTORISTA
                                ? servico.getMotorista().getId().equals(usuarioId)
                                : servico.getDemandante().getId().equals(usuarioId)))
                .map(servico -> resposta(servico, usuarioId))
                .toList();
    }

    /** Solicitações pendentes dos veículos do motorista logado, da mais antiga para a mais nova. */
    @Transactional(readOnly = true)
    public List<ServicoResponse> listarRecebidas(Long motoristaId) {
        return servicos.findByMotoristaIdAndStatusOrderByCriadoEmAsc(motoristaId, StatusServico.SOLICITADO)
                .stream()
                // o motorista do serviço é o dono do veículo; a conferência protege contra dado inconsistente
                .filter(servico -> servico.getVeiculo().getProprietario().getId().equals(motoristaId))
                .map(servico -> resposta(servico, motoristaId))
                .toList();
    }

    /** Quem não participa do serviço recebe 404, como se ele não existisse. */
    @Transactional(readOnly = true)
    public ServicoResponse consultar(Long usuarioId, Long servicoId) {
        Servico servico = servicos.buscarDoParticipante(servicoId, usuarioId)
                .orElseThrow(() -> NegocioException.naoEncontrado("Serviço não encontrado."));
        return resposta(servico, usuarioId);
    }

    /**
     * Muda o status conforme o fluxo e quem está pedindo. A mudança só é gravada se o serviço
     * ainda estiver no status que foi lido, então duas ações ao mesmo tempo não se sobrescrevem.
     */
    @Transactional
    public ServicoResponse alterarStatus(Long usuarioId, Long servicoId, StatusServico novo) {
        Servico servico = servicos.buscarDoParticipante(servicoId, usuarioId)
                .orElseThrow(() -> NegocioException.naoEncontrado("Serviço não encontrado."));
        boolean souMotorista = servico.getMotorista().getId().equals(usuarioId);
        StatusServico atual = servico.getStatus();

        if (!FluxoStatusServico.existe(atual, novo)) {
            throw NegocioException.conflito(
                    "Este serviço está " + atual + " e não pode passar para " + novo + ".");
        }
        if (!FluxoStatusServico.permitido(atual, novo, souMotorista)) {
            throw NegocioException.proibido(FluxoStatusServico.motivoDaNegacao(atual, novo, souMotorista));
        }
        if (servicos.atualizarStatus(servicoId, atual, novo, OffsetDateTime.now()) == 0) {
            throw NegocioException.conflito(
                    "Este serviço foi alterado por outra pessoa. Atualize a tela e tente de novo.");
        }
        return servicos.buscarDoParticipante(servicoId, usuarioId)
                .map(atualizado -> resposta(atualizado, usuarioId))
                .orElseThrow(() -> NegocioException.naoEncontrado("Serviço não encontrado."));
    }

    private static void validarCapacidade(SolicitacaoRequest dados, Veiculo veiculo) {
        if (dados.pesoKg() != null && veiculo.getCapacidadeKg() != null
                && dados.pesoKg().compareTo(veiculo.getCapacidadeKg()) > 0) {
            throw NegocioException.invalido("A carga passa da capacidade do veículo, que é de "
                    + veiculo.getCapacidadeKg().stripTrailingZeros().toPlainString() + " kg.");
        }
        if (dados.volumeM3() != null && veiculo.getCapacidadeM3() != null
                && dados.volumeM3().compareTo(veiculo.getCapacidadeM3()) > 0) {
            throw NegocioException.invalido("O volume passa da capacidade do veículo, que é de "
                    + veiculo.getCapacidadeM3().stripTrailingZeros().toPlainString() + " m³.");
        }
    }

    private static ServicoResponse resposta(Servico servico, Long usuarioId) {
        boolean souMotorista = servico.getMotorista().getId().equals(usuarioId);
        return ServicoResponse.de(servico, souMotorista,
                FluxoStatusServico.acoes(servico.getStatus(), souMotorista));
    }
}
