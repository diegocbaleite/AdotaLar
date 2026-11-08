package br.com.adocao.system.dto.error;

public record ApiErrorResponse(
        int status,
        String mensagem
) {
}
