package br.com.adocao.system.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record ResumoAdminDTO(
        @Schema(description = "Solicitações aguardando decisão (status PENDENTE)")
        long adocoesPendentes,
        @Schema(description = "Adoções em vigor (status APROVADA); não inclui as desfeitas")
        long adocoesAprovadas,
        @Schema(description = "Animais com status DISPONIVEL")
        long animaisDisponiveis,
        @Schema(description = "Animais com status ADOTADO, inclusive os marcados manualmente")
        long animaisAdotados,
        @Schema(description = "Abrigos cadastrados")
        long abrigos,
        @Schema(description = "Usuários com a conta ativa, inclusive administradores")
        long usuariosAtivos,
        @Schema(description = "Usuários com a conta desativada")
        long usuariosInativos,
        @Schema(description = "Doações informadas aguardando confirmação de recebimento")
        long doacoesInformadas,
        @Schema(description = "Soma, em reais, das doações com recebimento confirmado")
        BigDecimal totalDoacoesConfirmadas,
        @Schema(description = "Promessas de ração aguardando a entrega")
        long doacoesRacaoPrometidas,
        @Schema(description = "Soma, em kg, da ração já recebida")
        long racaoRecebidaKg
) {
}
