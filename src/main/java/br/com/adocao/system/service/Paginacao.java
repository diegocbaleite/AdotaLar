package br.com.adocao.system.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class Paginacao {

    private static final int TAMANHO_MAXIMO = 100;

    private Paginacao() {
    }

    static Pageable criar(int page, int size, Sort ordem) {
        if (page < 0 || size < 1 || size > TAMANHO_MAXIMO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Paginação inválida: page deve ser maior ou igual a 0 e size entre 1 e " + TAMANHO_MAXIMO
            );
        }

        return PageRequest.of(page, size, ordem);
    }
}
