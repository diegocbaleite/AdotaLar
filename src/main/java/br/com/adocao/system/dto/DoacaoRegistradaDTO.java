package br.com.adocao.system.dto;

import java.math.BigDecimal;

// Resposta pública: traz o necessário para pagar, sem dados de outros doadores.
public record DoacaoRegistradaDTO(
        Long idDoacao,
        String nomeAbrigo,
        String chavePix,
        BigDecimal valor
) {
}
