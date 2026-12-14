package br.com.truckservices.dto.veiculo;

import br.com.truckservices.model.PerfilMotorista;
import br.com.truckservices.model.Usuario;

/** Dados do motorista que qualquer usuário logado pode ver. Sem CPF, CNH, e-mail ou telefone. */
public record MotoristaPublicoResponse(
        Long id,
        String nome,
        String fotoUrl,
        String cidade,
        String estado,
        String bio,
        boolean disponivel) {

    public static MotoristaPublicoResponse de(Usuario usuario, PerfilMotorista perfil) {
        return new MotoristaPublicoResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getFotoUrl(),
                perfil == null ? null : perfil.getCidade(),
                perfil == null ? null : perfil.getEstado(),
                perfil == null ? null : perfil.getBio(),
                perfil != null && perfil.isDisponivel());
    }
}
