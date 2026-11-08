package br.com.adocao.system.repository;

import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.model.Adocao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AdocaoRepository extends JpaRepository<Adocao, Long> {

    @EntityGraph(attributePaths = {"usuario", "animal"})
    List<Adocao> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"usuario", "animal"})
    List<Adocao> findByUsuarioIdOrderByIdDesc(Long idUsuario);

    @EntityGraph(attributePaths = {"usuario", "animal"})
    Page<Adocao> findByStatus(StatusAdocao status, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"usuario", "animal"})
    Page<Adocao> findAll(Pageable pageable);

    List<Adocao> findByAnimalIdAndStatus(Long idAnimal, StatusAdocao status);

    long countByStatus(StatusAdocao status);

    boolean existsByUsuarioIdAndStatusIn(Long idUsuario, Collection<StatusAdocao> status);

    boolean existsByAnimalIdAndStatusIn(Long idAnimal, Collection<StatusAdocao> status);

    boolean existsByAnimalIdAndStatus(Long idAnimal, StatusAdocao status);

    boolean existsByUsuarioIdAndAnimalIdAndStatusIn(Long idUsuario, Long idAnimal, Collection<StatusAdocao> status);

    // A exclusão só chega aqui depois de confirmar que não há registros ativos.
    @Modifying
    @Query("delete from Adocao a where a.usuario.id = :id")
    void excluirHistoricoDoUsuario(@Param("id") Long id);

    @Modifying
    @Query("delete from Adocao a where a.animal.id = :id")
    void excluirHistoricoDoAnimal(@Param("id") Long id);
}
