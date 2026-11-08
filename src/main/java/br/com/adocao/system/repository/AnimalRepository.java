package br.com.adocao.system.repository;

import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.model.Animal;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AnimalRepository extends JpaRepository<Animal, Long>, JpaSpecificationExecutor<Animal> {

    @Override
    @EntityGraph(attributePaths = "abrigo")
    Page<Animal> findAll(Specification<Animal> filtro, Pageable pageable);

    long countByStatus(StatusAnimal status);

    boolean existsByAbrigoIdAbrigo(Long idAbrigo);

    @Query("select distinct a.especie from Animal a order by a.especie")
    List<String> listarEspecies();

    // Trava o animal para que operações simultâneas não adotem o mesmo animal.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Animal a where a.id = :id")
    Optional<Animal> buscarComTrava(@Param("id") Long id);
}
