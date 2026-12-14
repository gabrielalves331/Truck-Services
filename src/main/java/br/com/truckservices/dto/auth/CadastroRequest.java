package br.com.truckservices.dto.auth;

import br.com.truckservices.dto.usuario.PerfilMotoristaRequest;
import br.com.truckservices.model.enums.NomePapel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

public record CadastroRequest(
        @NotBlank(message = "Informe o nome")
        @Size(max = 120, message = "O nome pode ter até 120 caracteres")
        String nome,

        @NotBlank(message = "Informe o CPF")
        @Pattern(regexp = "\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}", message = "O CPF tem 11 números")
        String cpf,

        @NotBlank(message = "Informe o e-mail")
        @Email(message = "E-mail inválido")
        @Size(max = 150, message = "O e-mail pode ter até 150 caracteres")
        String email,

        @NotBlank(message = "Informe o telefone")
        @Size(max = 20, message = "O telefone pode ter até 20 caracteres")
        String telefone,

        @NotBlank(message = "Informe a senha")
        @Size(min = 8, max = 72, message = "A senha deve ter de 8 a 72 caracteres")
        String senha,

        @Past(message = "A data de nascimento deve estar no passado")
        LocalDate dataNascimento,

        @NotEmpty(message = "Escolha pelo menos um perfil")
        Set<NomePapel> papeis,

        /** Obrigatório para quem escolhe o perfil MOTORISTA. */
        @Valid
        PerfilMotoristaRequest motorista) {

    public CadastroRequest {
        cpf = cpf == null ? null : cpf.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    /** Impede que senha e documentos apareçam em logs. */
    @Override
    public String toString() {
        return "CadastroRequest[papeis=" + papeis + "]";
    }
}
