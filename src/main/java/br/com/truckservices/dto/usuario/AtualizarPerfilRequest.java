package br.com.truckservices.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** E-mail e CPF não são alterados por aqui. */
public record AtualizarPerfilRequest(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "O nome pode ter até 120 caracteres")
        String nome,

        @NotBlank(message = "Informe o telefone")
        @Size(max = 20, message = "O telefone pode ter até 20 caracteres")
        String telefone,

        @Past(message = "A data de nascimento deve estar no passado")
        LocalDate dataNascimento,

        @Size(max = 255, message = "O endereço da foto é longo demais")
        @Pattern(regexp = "https?://\\S+", message = "A foto deve ser um endereço http ou https")
        String fotoUrl) {

    public AtualizarPerfilRequest {
        fotoUrl = fotoUrl == null || fotoUrl.isBlank() ? null : fotoUrl.strip();
    }
}
