package br.com.adocao.system.dto;

import jakarta.validation.constraints.*;

public record NecessidadeRacaoRequestDTO(

        @NotNull(message = "Escolha o abrigo")
        Long idAbrigo,

        @NotBlank(message = "Descreva a ração necessária")
        @Size(max = 120, message = "A descrição deve ter no máximo 120 caracteres")
        String descricao,

        @NotNull(message = "Informe a meta em kg")
        @Min(value = 1, message = "A meta mínima é 1 kg")
        @Max(value = 100000, message = "A meta máxima é 100.000 kg")
        Integer metaKg
) {
}
