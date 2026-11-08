package br.com.adocao.system.model;

import br.com.adocao.system.enums.StatusDoacao;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Registro informado pelo doador: o pagamento acontece fora do sistema, por PIX direto ao abrigo.
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "doacao")
public class Doacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_doacao")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_abrigo", nullable = false)
    private Abrigo abrigo;

    @Column(name = "nome_doador", length = 100)
    private String nomeDoador;

    @Column(name = "email_doador", length = 120)
    private String emailDoador;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valor;

    @Column(length = 255)
    private String mensagem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusDoacao status = StatusDoacao.INFORMADA;

    @Column(name = "data_doacao", nullable = false)
    private LocalDateTime dataDoacao = LocalDateTime.now();

    @Version
    @Column(nullable = false)
    private Long versao;
}
