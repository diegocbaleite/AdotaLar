package br.com.adocao.system.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record DoacaoRacaoRequestDTO(

        @NotNull(message = "Escolha o que deseja doar")
        Long idNecessidade,

        @NotBlank(message = "Informe seu nome")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nomeDoador,

        @NotBlank(message = "Informe um telefone ou e-mail para contato")
        @Size(max = 120, message = "O contato deve ter no máximo 120 caracteres")
        String contato,

        @NotNull(message = "Informe a quantidade em kg")
        @Min(value = 1, message = "A quantidade mínima é 1 kg")
        @Max(value = 10000, message = "A quantidade máxima é 10.000 kg")
        Integer quantidadeKg,

        @FutureOrPresent(message = "A data de entrega não pode estar no passado")
        LocalDate dataEntrega
) {
}
