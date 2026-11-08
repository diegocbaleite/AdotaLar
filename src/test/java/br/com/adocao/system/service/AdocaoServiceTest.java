package br.com.adocao.system.service;

import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.model.Adocao;
import br.com.adocao.system.model.Animal;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import br.com.adocao.system.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdocaoServiceTest {

    @Mock
    private AdocaoRepository adocaoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AnimalRepository animalRepository;

    @Mock
    private UsuarioAutenticado usuarioAutenticado;

    @InjectMocks
    private AdocaoService adocaoService;

    @Test
    void aprovarAdotaOAnimalERecusaAsDemaisPendentes() {
        Adocao adocao = adocao(1L, StatusAnimal.DISPONIVEL, StatusAdocao.PENDENTE);
        Adocao outra = adocao(9L, StatusAnimal.DISPONIVEL, StatusAdocao.PENDENTE);

        when(adocaoRepository.findById(1L)).thenReturn(Optional.of(adocao));
        when(animalRepository.buscarComTrava(2L)).thenReturn(Optional.of(adocao.getAnimal()));
        when(adocaoRepository.save(any())).thenAnswer(chamada -> chamada.getArgument(0));
        when(adocaoRepository.findByAnimalIdAndStatus(2L, StatusAdocao.PENDENTE)).thenReturn(List.of(adocao, outra));

        assertThat(adocaoService.aprovar(1L).status()).isEqualTo(StatusAdocao.APROVADA);
        assertThat(adocao.getAnimal().getStatus()).isEqualTo(StatusAnimal.ADOTADO);
        assertThat(outra.getStatus()).isEqualTo(StatusAdocao.RECUSADA);
    }

    @Test
    void aprovarRecusaAnimalJaAdotado() {
        Adocao adocao = adocao(1L, StatusAnimal.ADOTADO, StatusAdocao.PENDENTE);

        when(adocaoRepository.findById(1L)).thenReturn(Optional.of(adocao));
        when(animalRepository.buscarComTrava(2L)).thenReturn(Optional.of(adocao.getAnimal()));

        assertConflito(() -> adocaoService.aprovar(1L));

        assertThat(adocao.getStatus()).isEqualTo(StatusAdocao.PENDENTE);
        verify(adocaoRepository, never()).save(any());
    }

    @Test
    void transicoesInvalidasRetornamConflito() {
        lenient().when(usuarioAutenticado.isAdmin()).thenReturn(true);

        for (StatusAdocao encerrado : List.of(StatusAdocao.CANCELADA, StatusAdocao.RECUSADA, StatusAdocao.DESFEITA)) {
            Adocao adocao = adocao(1L, StatusAnimal.DISPONIVEL, encerrado);
            when(adocaoRepository.findById(1L)).thenReturn(Optional.of(adocao));

            assertConflito(() -> adocaoService.aprovar(1L));
            assertConflito(() -> adocaoService.cancelar(1L));
            assertConflito(() -> adocaoService.desfazer(1L));
        }

        Adocao aprovada = adocao(1L, StatusAnimal.ADOTADO, StatusAdocao.APROVADA);
        when(adocaoRepository.findById(1L)).thenReturn(Optional.of(aprovada));
        assertConflito(() -> adocaoService.cancelar(1L));

        Adocao pendente = adocao(1L, StatusAnimal.DISPONIVEL, StatusAdocao.PENDENTE);
        when(adocaoRepository.findById(1L)).thenReturn(Optional.of(pendente));
        assertConflito(() -> adocaoService.desfazer(1L));
    }

    private void assertConflito(Runnable acao) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ResponseStatusException.class, ex ->
                        assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    private Adocao adocao(Long id, StatusAnimal statusAnimal, StatusAdocao status) {
        Usuario usuario = new Usuario();
        usuario.setId(3L);

        Animal animal = new Animal();
        animal.setId(2L);
        animal.setStatus(statusAnimal);

        Adocao adocao = new Adocao();
        adocao.setId(id);
        adocao.setUsuario(usuario);
        adocao.setAnimal(animal);
        adocao.setStatus(status);
        return adocao;
    }
}
