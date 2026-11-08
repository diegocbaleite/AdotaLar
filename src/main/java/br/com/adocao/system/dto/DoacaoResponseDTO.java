package br.com.adocao.system.dto;

import br.com.adocao.system.enums.StatusDoacao;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DoacaoResponseDTO(
        Long idDoacao,
        String nomeAbrigo,
        String nomeDoador,
        String emailDoador,
        BigDecimal valor,
        String mensagem,
        StatusDoacao status,
        LocalDateTime dataDoacao
) {
}
