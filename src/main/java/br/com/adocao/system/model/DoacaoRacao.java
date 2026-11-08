package br.com.adocao.system.model;

import br.com.adocao.system.enums.StatusDoacaoRacao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "doacao_racao")
public class DoacaoRacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_doacao_racao")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_necessidade", nullable = false)
    private NecessidadeRacao necessidade;

    @Column(name = "nome_doador", nullable = false, length = 100)
    private String nomeDoador;

    @Column(nullable = false, length = 120)
    private String contato;

    @Column(name = "quantidade_kg", nullable = false)
    private Integer quantidadeKg;

    @Column(name = "data_entrega")
    private LocalDate dataEntrega;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusDoacaoRacao status = StatusDoacaoRacao.PROMETIDA;

    @Column(name = "data_registro", nullable = false)
    private LocalDateTime dataRegistro = LocalDateTime.now();

    @Version
    @Column(nullable = false)
    private Long versao;
}
