package br.com.adocao.system.service;

import br.com.adocao.system.dto.AdocaoRequestDTO;
import br.com.adocao.system.dto.AdocaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.mapper.AdocaoMapper;
import br.com.adocao.system.model.Adocao;
import br.com.adocao.system.model.Animal;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import br.com.adocao.system.security.UsuarioAutenticado;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

/**
 * Transições permitidas (qualquer outra retorna 409):
 * PENDENTE -> APROVADA, ao aprovar;
 * PENDENTE -> CANCELADA, ao cancelar;
 * PENDENTE -> RECUSADA, quando o animal é adotado por outra via;
 * APROVADA -> DESFEITA, ao desfazer (o animal volta a ficar disponível).
 */
@Service
@AllArgsConstructor
public class AdocaoService {

    private static final List<StatusAdocao> ATIVAS = List.of(StatusAdocao.PENDENTE, StatusAdocao.APROVADA);

    private final AdocaoRepository adocaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final AnimalRepository animalRepository;
    private final UsuarioAutenticado usuarioAutenticado;

    // =====================================================
    // CRIAR ADOÇÃO
    // =====================================================
    @Transactional
    public AdocaoResponseDTO criar(AdocaoRequestDTO dto) {

        usuarioAutenticado.exigirProprioOuAdmin(dto.idUsuario());

        Usuario usuario = buscarUsuario(dto.idUsuario());
        Animal animal = buscarAnimalComTrava(dto.idAnimal());

        validarAnimalDisponivel(animal);
        validarSolicitacaoNaoDuplicada(dto);

        Adocao adocao = new Adocao();

        adocao.setUsuario(usuario);
        adocao.setAnimal(animal);
        adocao.setDataAdocao(LocalDate.now());

        return AdocaoMapper.toResponse(adocaoRepository.save(adocao));
    }

    // =====================================================
    // LISTAR
    // =====================================================
    public List<AdocaoResponseDTO> listar() {

        // Usuário comum vê apenas as próprias solicitações.
        List<Adocao> adocoes = usuarioAutenticado.isAdmin()
                ? adocaoRepository.findAllByOrderByIdDesc()
                : adocaoRepository.findByUsuarioIdOrderByIdDesc(usuarioAutenticado.id());

        return adocoes
                .stream()
                .map(AdocaoMapper::toResponse)
                .toList();
    }

    public PaginaDTO<AdocaoResponseDTO> listarPaginado(String status, int page, int size) {

        Pageable pageable = Paginacao.criar(page, size, Sort.by(Sort.Direction.DESC, "id"));

        Page<Adocao> pagina = status == null || status.isBlank()
                ? adocaoRepository.findAll(pageable)
                : adocaoRepository.findByStatus(converterStatus(status), pageable);

        return PaginaDTO.de(pagina, AdocaoMapper::toResponse);
    }

    // =====================================================
    // BUSCAR POR ID
    // =====================================================
    @Transactional
    public AdocaoResponseDTO buscar(Long id) {

        Adocao adocao = buscarAdocao(id);

        usuarioAutenticado.exigirProprioOuAdmin(adocao.getUsuario().getId());

        return AdocaoMapper.toResponse(adocao);
    }

    // =====================================================
    // TROCAR ANIMAL OU USUÁRIO DE UMA SOLICITAÇÃO PENDENTE
    // =====================================================
    @Transactional
    public AdocaoResponseDTO atualizar(
            Long id,
            AdocaoRequestDTO dto
    ) {

        Adocao adocao = buscarAdocao(id);

        usuarioAutenticado.exigirProprioOuAdmin(adocao.getUsuario().getId());
        usuarioAutenticado.exigirProprioOuAdmin(dto.idUsuario());

        exigirPendente(adocao, "Somente solicitações pendentes podem ser alteradas");

        boolean mudou = !adocao.getUsuario().getId().equals(dto.idUsuario())
                || !adocao.getAnimal().getId().equals(dto.idAnimal());

        Usuario usuario = buscarUsuario(dto.idUsuario());
        Animal animal = buscarAnimalComTrava(dto.idAnimal());

        validarAnimalDisponivel(animal);

        if (mudou) {
            validarSolicitacaoNaoDuplicada(dto);
        }

        adocao.setUsuario(usuario);
        adocao.setAnimal(animal);

        return AdocaoMapper.toResponse(adocaoRepository.save(adocao));
    }

    // =====================================================
    // CANCELAR
    // =====================================================
    @Transactional
    public AdocaoResponseDTO cancelar(Long id) {

        Adocao adocao = buscarAdocao(id);

        usuarioAutenticado.exigirProprioOuAdmin(adocao.getUsuario().getId());

        exigirPendente(adocao, "Somente solicitações pendentes podem ser canceladas");

        adocao.setStatus(StatusAdocao.CANCELADA);

        return AdocaoMapper.toResponse(adocaoRepository.save(adocao));
    }

    // =====================================================
    // APROVAR
    // =====================================================
    @Transactional
    public AdocaoResponseDTO aprovar(Long id) {

        Adocao adocao = buscarAdocao(id);

        exigirPendente(adocao, "Somente solicitações pendentes podem ser aprovadas");

        Animal animal = buscarAnimalComTrava(adocao.getAnimal().getId());

        // Com o animal travado, só uma aprovação simultânea o encontra disponível.
        validarAnimalDisponivel(animal);

        adocao.setStatus(StatusAdocao.APROVADA);
        animal.setStatus(StatusAnimal.ADOTADO);

        Adocao salva = adocaoRepository.save(adocao);

        recusarPendentes(animal.getId(), salva.getId());

        return AdocaoMapper.toResponse(salva);
    }

    // =====================================================
    // DESFAZER
    // =====================================================
    @Transactional
    public AdocaoResponseDTO desfazer(Long id) {

        Adocao adocao = buscarAdocao(id);

        if (adocao.getStatus() != StatusAdocao.APROVADA) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Somente adoções aprovadas podem ser desfeitas"
            );
        }

        Animal animal = buscarAnimalComTrava(adocao.getAnimal().getId());

        adocao.setStatus(StatusAdocao.DESFEITA);
        animal.setStatus(StatusAnimal.DISPONIVEL);

        return AdocaoMapper.toResponse(adocaoRepository.save(adocao));
    }

    // =====================================================
    // USADOS AO ALTERAR O ANIMAL
    // =====================================================
    public void recusarPendentes(Long idAnimal, Long idAdocaoAprovada) {

        adocaoRepository.findByAnimalIdAndStatus(idAnimal, StatusAdocao.PENDENTE)
                .stream()
                .filter(pendente -> !pendente.getId().equals(idAdocaoAprovada))
                .forEach(pendente -> pendente.setStatus(StatusAdocao.RECUSADA));
    }

    private Adocao buscarAdocao(Long id) {
        return adocaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Adoção não encontrada"
                ));
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuário não encontrado"
                ));
    }

    private Animal buscarAnimalComTrava(Long id) {
        return animalRepository.buscarComTrava(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado"
                ));
    }

    private void exigirPendente(Adocao adocao, String mensagem) {
        if (adocao.getStatus() != StatusAdocao.PENDENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, mensagem);
        }
    }

    private void validarAnimalDisponivel(Animal animal) {
        if (animal.getStatus() != StatusAnimal.DISPONIVEL) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O animal não está disponível para adoção"
            );
        }
    }

    private void validarSolicitacaoNaoDuplicada(AdocaoRequestDTO dto) {
        if (adocaoRepository.existsByUsuarioIdAndAnimalIdAndStatusIn(dto.idUsuario(), dto.idAnimal(), ATIVAS)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe uma solicitação deste usuário para este animal"
            );
        }
    }

    private StatusAdocao converterStatus(String status) {
        try {
            return StatusAdocao.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status de adoção inválido");
        }
    }
}
