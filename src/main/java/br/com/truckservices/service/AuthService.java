package br.com.truckservices.service;

import br.com.truckservices.dto.auth.CadastroRequest;
import br.com.truckservices.dto.auth.LoginRequest;
import br.com.truckservices.dto.auth.TokenResponse;
import br.com.truckservices.dto.usuario.UsuarioResponse;
import br.com.truckservices.exception.NegocioException;
import br.com.truckservices.model.Papel;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.enums.NomePapel;
import br.com.truckservices.repository.PapelRepository;
import br.com.truckservices.repository.PerfilMotoristaRepository;
import br.com.truckservices.repository.UsuarioRepository;
import br.com.truckservices.security.TokenService;
import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String CREDENCIAIS_INVALIDAS = "E-mail ou senha inválidos.";

    private final UsuarioRepository usuarios;
    private final PapelRepository papeis;
    private final PerfilMotoristaRepository perfis;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String hashSemDono;

    public AuthService(UsuarioRepository usuarios, PapelRepository papeis,
            PerfilMotoristaRepository perfis, PasswordEncoder passwordEncoder,
            TokenService tokenService) {
        this.usuarios = usuarios;
        this.papeis = papeis;
        this.perfis = perfis;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.hashSemDono = passwordEncoder.encode("senha-que-ninguem-usa");
    }

    @Transactional
    public UsuarioResponse cadastrar(CadastroRequest dados) {
        validar(dados);
        String cpf = dados.cpf().replaceAll("\\D", "");
        if (usuarios.existsByEmail(dados.email())) {
            throw NegocioException.conflito("Este e-mail já está em uso.");
        }
        if (usuarios.existsByCpf(cpf)) {
            throw NegocioException.conflito("Este CPF já está em uso.");
        }

        Usuario usuario = new Usuario(dados.nome().strip(), cpf, dados.email(),
                passwordEncoder.encode(dados.senha()));
        usuario.setTelefone(dados.telefone().strip());
        usuario.setDataNascimento(dados.dataNascimento());
        for (NomePapel nome : dados.papeis()) {
            usuario.adicionarPapel(buscarPapel(nome));
        }
        usuarios.save(usuario);

        PerfilMotorista perfil = null;
        if (dados.papeis().contains(NomePapel.MOTORISTA)) {
            perfil = new PerfilMotorista(usuario);
            dados.motorista().aplicarEm(perfil);
            perfis.save(perfil);
        }
        return UsuarioResponse.de(usuario, perfil);
    }

    @Transactional(readOnly = true)
    public TokenResponse entrar(LoginRequest dados) {
        Usuario usuario = usuarios.findByEmail(dados.email()).orElse(null);
        // a comparação ocorre mesmo sem usuário, para o tempo de resposta não revelar e-mails
        String hash = usuario == null ? hashSemDono : usuario.getSenhaHash();
        boolean senhaCorreta = passwordEncoder.matches(dados.senha(), hash);
        if (usuario == null || !senhaCorreta || !usuario.isAtivo()) {
            throw NegocioException.naoAutenticado(CREDENCIAIS_INVALIDAS);
        }
        return tokenService.gerar(usuario);
    }

    private void validar(CadastroRequest dados) {
        if (dados.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw NegocioException.invalido("A senha é longa demais. Use menos acentos ou menos caracteres.");
        }
        if (dados.papeis().contains(NomePapel.MOTORISTA)) {
            if (dados.motorista() == null) {
                throw NegocioException.invalido("Informe a CNH e a região onde você atua.");
            }
            if (dados.motorista().localizacaoIncompleta()) {
                throw NegocioException.invalido("Informe latitude e longitude juntas.");
            }
        }
    }

    private Papel buscarPapel(NomePapel nome) {
        return papeis.findByNome(nome)
                .orElseThrow(() -> new IllegalStateException("Papel ausente no banco: " + nome));
    }
}
