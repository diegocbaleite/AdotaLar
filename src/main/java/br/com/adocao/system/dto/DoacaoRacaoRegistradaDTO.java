package br.com.adocao.system.dto;

public record DoacaoRacaoRegistradaDTO(
        Long idDoacao,
        String nomeAbrigo,
        String enderecoAbrigo,
        String telefoneAbrigo,
        String descricao,
        Integer quantidadeKg
) {
}
