package br.com.adocao.system.repository;

import br.com.adocao.system.dto.NecessidadeRacaoDTO;
import br.com.adocao.system.model.NecessidadeRacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NecessidadeRacaoRepository extends JpaRepository<NecessidadeRacao, Long> {

    boolean existsByAbrigoIdAbrigo(Long idAbrigo);

    // Os totais são somados no banco, em uma única consulta.
    @Query("""
            select new br.com.adocao.system.dto.NecessidadeRacaoDTO(
                n.id, a.idAbrigo, a.nome, a.endereco, a.telefone, n.descricao, n.metaKg, n.ativa,
                coalesce(sum(case when d.status = br.com.adocao.system.enums.StatusDoacaoRacao.RECEBIDA then d.quantidadeKg else 0 end), 0L),
                coalesce(sum(case when d.status = br.com.adocao.system.enums.StatusDoacaoRacao.PROMETIDA then d.quantidadeKg else 0 end), 0L))
            from NecessidadeRacao n
            join n.abrigo a
            left join DoacaoRacao d on d.necessidade = n
            where n.ativa = true or :incluirEncerradas = true
            group by n.id, a.idAbrigo, a.nome, a.endereco, a.telefone, n.descricao, n.metaKg, n.ativa
            order by n.ativa desc, n.id desc
            """)
    List<NecessidadeRacaoDTO> listarComTotais(@Param("incluirEncerradas") boolean incluirEncerradas);
}
