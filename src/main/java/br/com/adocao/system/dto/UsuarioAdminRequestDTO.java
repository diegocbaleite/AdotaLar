package br.com.adocao.system.dto;

import br.com.adocao.system.enums.Perfil;
import jakarta.validation.constraints.*;

public record UsuarioAdminRequestDTO(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "E-mail inválido")
        @Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres")
        String email,

        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
        String telefone,

        @Size(max = 200, message = "O endereço deve ter no máximo 200 caracteres")
        String endereco,

        @NotNull(message = "A idade é obrigatória")
        @Min(value = 18, message = "Idade mínima é 18 anos")
        @Max(value = 120, message = "Idade máxima é 120 anos")
        Integer idade,

        @NotNull(message = "A situação da conta é obrigatória")
        Boolean ativo,

        @NotNull(message = "O perfil é obrigatório")
        Perfil perfil
) {
}
