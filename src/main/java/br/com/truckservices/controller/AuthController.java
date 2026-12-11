package br.com.truckservices.controller;

import br.com.truckservices.dto.auth.CadastroRequest;
import br.com.truckservices.dto.auth.LoginRequest;
import br.com.truckservices.dto.auth.TokenResponse;
import br.com.truckservices.dto.usuario.UsuarioResponse;
import br.com.truckservices.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest dados) {
        return authService.cadastrar(dados);
    }

    @PostMapping("/login")
    public TokenResponse entrar(@Valid @RequestBody LoginRequest dados) {
        return authService.entrar(dados);
    }
}
