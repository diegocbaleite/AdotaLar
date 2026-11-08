package br.com.adocao.system.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "necessidade_racao")
public class NecessidadeRacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_necessidade")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_abrigo", nullable = false)
    private Abrigo abrigo;

    @Column(nullable = false, length = 120)
    private String descricao;

    @Column(name = "meta_kg", nullable = false)
    private Integer metaKg;

    @Column(nullable = false)
    private Boolean ativa = true;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao = LocalDateTime.now();
}
