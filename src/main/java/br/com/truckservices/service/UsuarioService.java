package br.com.truckservices.service;

import br.com.truckservices.dto.usuario.AtualizarPerfilRequest;
import br.com.truckservices.dto.usuario.PerfilMotoristaRequest;
import br.com.truckservices.dto.usuario.UsuarioResponse;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.repository.PerfilMotoristaRepository;
import br.com.truckservices.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O id do usuário vem sempre do token, nunca do corpo da requisição. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final PerfilMotoristaRepository perfis;

    public UsuarioService(UsuarioRepository usuarios, PerfilMotoristaRepository perfis) {
        this.usuarios = usuarios;
        this.perfis = perfis;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse meuPerfil(Long usuarioId) {
        Usuario usuario = buscarAtivo(usuarioId);
        return UsuarioResponse.de(usuario, perfis.findById(usuarioId).orElse(null));
    }

    @Transactional
    public UsuarioResponse atualizar(Long usuarioId, AtualizarPerfilRequest dados) {
        Usuario usuario = buscarAtivo(usuarioId);
        usuario.setNome(dados.nome().strip());
        usuario.setTelefone(dados.telefone().strip());
        usuario.setDataNascimento(dados.dataNascimento());
        usuario.setFotoUrl(dados.fotoUrl());
        return UsuarioResponse.de(usuario, perfis.findById(usuarioId).orElse(null));
    }

    @Transactional
    public UsuarioResponse atualizarMotorista(Long usuarioId, PerfilMotoristaRequest dados) {
        Usuario usuario = buscarAtivo(usuarioId);
        if (!usuario.temPapel(NomePapel.MOTORISTA)) {
            throw NegocioException.proibido("Apenas motoristas têm esses dados.");
        }
        if (dados.localizacaoIncompleta()) {
            throw NegocioException.invalido("Informe latitude e longitude juntas.");
        }
        PerfilMotorista perfil = perfis.findById(usuarioId)
                .orElseGet(() -> new PerfilMotorista(usuario));
        dados.aplicarEm(perfil);
        perfis.save(perfil);
        return UsuarioResponse.de(usuario, perfil);
    }

    private Usuario buscarAtivo(Long usuarioId) {
        return usuarios.findById(usuarioId)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> NegocioException.naoAutenticado("Conta indisponível."));
    }
}
