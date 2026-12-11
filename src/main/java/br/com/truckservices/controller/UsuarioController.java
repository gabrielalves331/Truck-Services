package br.com.truckservices.controller;

import br.com.truckservices.dto.usuario.AtualizarPerfilRequest;
import br.com.truckservices.dto.usuario.PerfilMotoristaRequest;
import br.com.truckservices.dto.usuario.UsuarioResponse;
import br.com.truckservices.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios/me")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public UsuarioResponse meuPerfil(@AuthenticationPrincipal Jwt token) {
        return usuarioService.meuPerfil(idDe(token));
    }

    @PutMapping
    public UsuarioResponse atualizar(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody AtualizarPerfilRequest dados) {
        return usuarioService.atualizar(idDe(token), dados);
    }

    @PutMapping("/motorista")
    public UsuarioResponse atualizarMotorista(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody PerfilMotoristaRequest dados) {
        return usuarioService.atualizarMotorista(idDe(token), dados);
    }

    private static Long idDe(Jwt token) {
        return Long.valueOf(token.getSubject());
    }
}
