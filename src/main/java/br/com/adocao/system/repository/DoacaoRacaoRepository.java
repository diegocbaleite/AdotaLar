package br.com.adocao.system.repository;

import br.com.adocao.system.enums.StatusDoacaoRacao;
import br.com.adocao.system.model.DoacaoRacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoacaoRacaoRepository extends JpaRepository<DoacaoRacao, Long> {

    @Override
    @EntityGraph(attributePaths = {"necessidade", "necessidade.abrigo"})
    Page<DoacaoRacao> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"necessidade", "necessidade.abrigo"})
    Page<DoacaoRacao> findByStatus(StatusDoacaoRacao status, Pageable pageable);

    long countByStatus(StatusDoacaoRacao status);

    @Query("select coalesce(sum(d.quantidadeKg), 0L) from DoacaoRacao d where d.status = :status")
    long somarKgPorStatus(@Param("status") StatusDoacaoRacao status);
}
