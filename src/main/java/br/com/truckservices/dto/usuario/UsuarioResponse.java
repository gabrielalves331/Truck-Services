package br.com.truckservices.dto.usuario;

import br.com.truckservices.model.Papel;
import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Usuario;
import br.com.truckservices.model.enums.NomePapel;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** Perfil do próprio usuário. Nunca inclui a senha; o CPF sai mascarado. */
public record UsuarioResponse(
        Long id,
        String nome,
        String cpf,
        String email,
        String telefone,
        LocalDate dataNascimento,
        String fotoUrl,
        Set<NomePapel> papeis,
        OffsetDateTime criadoEm,
        PerfilMotoristaResponse motorista) {

    public static UsuarioResponse de(Usuario usuario, PerfilMotorista perfil) {
        Set<NomePapel> papeis = usuario.getPapeis().stream()
                .map(Papel::getNome)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(NomePapel.class)));
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                "***.***.***-" + usuario.getCpf().substring(9),
                usuario.getEmail(),
                usuario.getTelefone(),
                usuario.getDataNascimento(),
                usuario.getFotoUrl(),
                papeis,
                usuario.getCriadoEm(),
                perfil == null ? null : PerfilMotoristaResponse.de(perfil));
    }
}
