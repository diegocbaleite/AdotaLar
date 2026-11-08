package br.com.adocao.system.model;

import br.com.adocao.system.enums.StatusAdocao;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "adocao")
public class Adocao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_adocao")
    private Long id;

    @NotNull(message = "O usuário é obrigatório.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @NotNull(message = "O animal é obrigatório.")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_animal", nullable = false)
    private Animal animal;

    @NotNull(message = "A data da adoção é obrigatória.")
    @Column(name = "data_adocao", nullable = false)
    private LocalDate dataAdocao = LocalDate.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAdocao status = StatusAdocao.PENDENTE;

    // Evita que uma operação concorrente sobrescreva uma mudança de status já gravada.
    @Version
    @Column(nullable = false)
    private Long versao;

    // Colunas UNIQUE preenchidas só em registros ativos; ver a migração V2.
    @Column(name = "animal_aprovado", unique = true)
    private Long animalAprovado;

    @Column(name = "solicitacao_ativa", unique = true, length = 40)
    private String solicitacaoAtiva;

    @PrePersist
    @PreUpdate
    void sincronizarRestricoes() {
        animalAprovado = status == StatusAdocao.APROVADA ? animal.getId() : null;
        solicitacaoAtiva = status.ativa() ? usuario.getId() + ":" + animal.getId() : null;
    }
}
