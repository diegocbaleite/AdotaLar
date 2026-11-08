package br.com.adocao.system.dto;

import br.com.adocao.system.enums.Perfil;

import java.time.Instant;

public record SessaoResponseDTO(
        boolean autenticado,
        Long id,
        String nome,
        Perfil perfil,
        Instant expiraEm
) {

    public static SessaoResponseDTO anonima() {
        return new SessaoResponseDTO(false, null, null, null, null);
    }
}
