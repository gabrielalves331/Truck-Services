package br.com.truckservices.security;

import br.com.truckservices.dto.auth.TokenResponse;
import br.com.truckservices.model.Papel;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.enums.NomePapel;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    public static final String EMISSOR = "truck-services";
    public static final String CLAIM_PAPEIS = "papeis";

    private final JwtEncoder encoder;
    private final Duration validade;

    public TokenService(JwtEncoder encoder, @Value("${app.jwt.validade:2h}") Duration validade) {
        this.encoder = encoder;
        this.validade = validade;
    }

    /** O token carrega só o id do usuário e os papéis. */
    public TokenResponse gerar(Usuario usuario) {
        Set<NomePapel> papeis = usuario.getPapeis().stream()
                .map(Papel::getNome)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(NomePapel.class)));
        Instant agora = Instant.now();
        JwtClaimsSet dados = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject(String.valueOf(usuario.getId()))
                .issuedAt(agora)
                .expiresAt(agora.plus(validade))
                .claim(CLAIM_PAPEIS, papeis.stream().map(Enum::name).toList())
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecalho, dados)).getTokenValue();
        return new TokenResponse(token, "Bearer", validade.toSeconds(),
                usuario.getId(), usuario.getNome(), papeis);
    }
}
