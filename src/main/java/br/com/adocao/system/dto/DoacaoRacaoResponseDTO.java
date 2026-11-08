package br.com.adocao.system.dto;

import br.com.adocao.system.enums.StatusDoacaoRacao;

import java.time.LocalDate;

public record DoacaoRacaoResponseDTO(
        Long idDoacao,
        String nomeAbrigo,
        String descricao,
        String nomeDoador,
        String contato,
        Integer quantidadeKg,
        LocalDate dataEntrega,
        StatusDoacaoRacao status
) {
}
