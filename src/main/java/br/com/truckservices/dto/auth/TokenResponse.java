package br.com.truckservices.dto.auth;

import br.com.truckservices.model.enums.NomePapel;
import java.util.Set;

/** Os papéis permitem à tela decidir o que mostrar. */
public record TokenResponse(
        String token,
        String tipo,
        long expiraEmSegundos,
        Long usuarioId,
        String nome,
        Set<NomePapel> papeis) {
}
