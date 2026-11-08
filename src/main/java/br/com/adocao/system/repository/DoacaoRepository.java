package br.com.adocao.system.repository;

import br.com.adocao.system.enums.StatusDoacao;
import br.com.adocao.system.model.Doacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface DoacaoRepository extends JpaRepository<Doacao, Long> {

    @Override
    @EntityGraph(attributePaths = "abrigo")
    Page<Doacao> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "abrigo")
    Page<Doacao> findByStatus(StatusDoacao status, Pageable pageable);

    boolean existsByAbrigoIdAbrigo(Long idAbrigo);

    long countByStatus(StatusDoacao status);

    @Query("select coalesce(sum(d.valor), 0) from Doacao d where d.status = :status")
    BigDecimal somarPorStatus(@Param("status") StatusDoacao status);
}
