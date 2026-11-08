package br.com.adocao.system.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record DoacaoRequestDTO(

        @NotNull(message = "Escolha o abrigo que vai receber a doação")
        Long idAbrigo,

        @NotNull(message = "Informe o valor da doação")
        @DecimalMin(value = "1.00", message = "O valor mínimo é R$ 1,00")
        @DecimalMax(value = "100000.00", message = "O valor máximo é R$ 100.000,00")
        @Digits(integer = 6, fraction = 2, message = "Informe um valor com até dois centavos")
        BigDecimal valor,

        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nomeDoador,

        @Email(message = "E-mail inválido")
        @Size(max = 120, message = "O e-mail deve ter no máximo 120 caracteres")
        String emailDoador,

        @Size(max = 255, message = "A mensagem deve ter no máximo 255 caracteres")
        String mensagem
) {
}
