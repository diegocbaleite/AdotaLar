package br.com.adocao.system.dto;

// Dados públicos de uma necessidade; não inclui informações dos doadores.
public record NecessidadeRacaoDTO(
        Long idNecessidade,
        Long idAbrigo,
        String nomeAbrigo,
        String enderecoAbrigo,
        String telefoneAbrigo,
        String descricao,
        Integer metaKg,
        Boolean ativa,
        Long recebidoKg,
        Long prometidoKg
) {
}
