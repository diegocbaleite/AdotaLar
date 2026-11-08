package br.com.adocao.system.repository;

import br.com.adocao.system.model.RecuperacaoSenha;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<RecuperacaoSenha> findByTokenHash(String tokenHash);

    boolean existsByUsuarioIdAndCriadaEmAfter(Long idUsuario, LocalDateTime limite);

    // Excluir é o que consome o token: em envios simultâneos, só um recebe 1 como resultado.
    @Modifying
    @Query("delete from RecuperacaoSenha r where r.tokenHash = :hash")
    int consumir(@Param("hash") String hash);

    @Modifying
    @Query("delete from RecuperacaoSenha r where r.usuario.id = :id")
    void excluirDoUsuario(@Param("id") Long id);

    @Modifying
    @Query("delete from RecuperacaoSenha r where r.expiraEm < :agora")
    void excluirExpiradas(@Param("agora") LocalDateTime agora);
}
