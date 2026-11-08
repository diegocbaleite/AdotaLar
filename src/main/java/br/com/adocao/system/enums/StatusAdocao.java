package br.com.adocao.system.enums;

public enum StatusAdocao {
    PENDENTE,
    APROVADA,
    RECUSADA,
    CANCELADA,
    DESFEITA;

    public boolean ativa() {
        return this == PENDENTE || this == APROVADA;
    }
}
