package br.com.adocao.system.mapper;

import br.com.adocao.system.dto.AdocaoResponseDTO;
import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.model.Adocao;

public class AdocaoMapper {

    private AdocaoMapper() {
    }

    public static AdocaoResponseDTO toResponse(Adocao adocao) {

        if (adocao == null) {
            return null;
        }

        return new AdocaoResponseDTO(
                adocao.getId(),
                adocao.getUsuario().getId(),
                adocao.getUsuario().getNome(),
                adocao.getAnimal().getId(),
                adocao.getAnimal().getNome(),
                adocao.getAnimal().getEspecie(),
                adocao.getAnimal().getFotoUrl(),
                adocao.getAnimal().getStatus(),
                adocao.getDataAdocao(),
                adocao.getStatus(),
                adocao.getStatus() == StatusAdocao.APROVADA
        );
    }
}
