package br.com.adocao.system.dto;

import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.enums.StatusAnimal;

import java.time.LocalDate;

public record AdocaoResponseDTO(
        Long idAdocao,
        Long idUsuario,
        String nomeUsuario,
        Long idAnimal,
        String nomeAnimal,
        String especieAnimal,
        String fotoUrlAnimal,
        StatusAnimal statusAnimal,
        LocalDate dataAdocao,
        StatusAdocao status,
        Boolean aprovado
) {
}
