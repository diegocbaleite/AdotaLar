package br.com.adocao.system.service;

import br.com.adocao.system.dto.AnimalRequestDTO;
import br.com.adocao.system.dto.AnimalResponseDTO;
import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.enums.UnidadeIdade;
import br.com.adocao.system.mapper.AnimalMapper;
import br.com.adocao.system.model.Abrigo;
import br.com.adocao.system.model.Animal;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@AllArgsConstructor
@Service
public class AnimalService {

    private static final int IDADE_MAXIMA_ANOS = 40;

    private static final List<StatusAdocao> ATIVAS = List.of(StatusAdocao.PENDENTE, StatusAdocao.APROVADA);

    private final AnimalRepository animalRepository;
    private final AbrigoRepository abrigoRepository;
    private final AdocaoRepository adocaoRepository;
    private final AdocaoService adocaoService;
    private final MinioService minioService;
    private final TransactionTemplate transacao;

    // BUSCAR POR ID
    @Transactional
    public AnimalResponseDTO buscar(Long id) {
        return AnimalMapper.toResponse(buscarAnimal(id));
    }

    // CRIAR
    public AnimalResponseDTO criar(AnimalRequestDTO dto) {

        validarDadosAnimal(dto);

        Abrigo abrigo = buscarAbrigo(dto.idAbrigo());

        Animal animal = AnimalMapper.toEntity(dto);
        animal.setAbrigo(abrigo);

        Animal salvo = animalRepository.save(animal);

        return AnimalMapper.toResponse(salvo);
    }

    // ATUALIZAR
    @Transactional
    public AnimalResponseDTO atualizar(Long id, AnimalRequestDTO dto) {

        Animal animal = animalRepository.buscarComTrava(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado"
                ));

        validarDadosAnimal(dto);

        Abrigo abrigo = buscarAbrigo(dto.idAbrigo());

        animal.setAbrigo(abrigo);
        animal.setNome(dto.nome());
        animal.setEspecie(dto.especie());
        animal.setRaca(dto.raca());
        // Reenviar a mesma idade não desloca a data de nascimento já gravada.
        if (!AnimalMapper.mesmaIdade(animal.getDataNascimento(), dto.idade(), dto.unidadeIdade())) {
            animal.setDataNascimento(AnimalMapper.dataNascimento(dto.idade(), dto.unidadeIdade()));
        }
        animal.setDescricao(dto.descricao());

        // A foto enviada por upload só muda pelo endpoint de foto.
        if (animal.getFotoObjeto() == null) {
            animal.setFotoUrl(dto.fotoUrl());
        }

        if (dto.status() != null && dto.status() != animal.getStatus()) {
            alterarStatus(animal, dto.status());
        }

        Animal atualizado = animalRepository.save(animal);

        return AnimalMapper.toResponse(atualizado);
    }

    // LISTAR COM PAGINAÇÃO, BUSCA E FILTROS
    public Page<AnimalResponseDTO> listar(
            String status,
            String nome,
            String especie,
            String ordem,
            int page,
            int size
    ) {

        Pageable pageable = Paginacao.criar(page, size, converterOrdem(ordem));

        return animalRepository
                .findAll(filtro(converterStatus(status), nome, especie), pageable)
                .map(AnimalMapper::toResponse);
    }

    public List<String> listarEspecies() {
        return animalRepository.listarEspecies();
    }

    // EXCLUIR
    @Transactional
    public void deletar(Long id) {

        Animal animal = animalRepository.buscarComTrava(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado"
                ));

        if (adocaoRepository.existsByAnimalIdAndStatusIn(id, ATIVAS)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O animal possui adoções pendentes ou aprovadas"
            );
        }

        // Registros encerrados de um animal removido não têm mais utilidade.
        adocaoRepository.excluirHistoricoDoAnimal(id);
        animalRepository.delete(animal);

        removerFotoAposConfirmar(animal.getFotoObjeto());
    }

    // ENVIAR FOTO
    public AnimalResponseDTO salvarFoto(Long id, MultipartFile foto) {

        buscarAnimal(id);

        // O envio fica fora da transação: o animal só é travado para gravar a referência,
        // o que impede que dados lidos antes do envio sobrescrevam uma aprovação.
        String novaFoto = minioService.uploadImagem(foto);

        try {
            return transacao.execute(status -> {
                Animal animal = buscarAnimalComTrava(id);

                removerFotoAposConfirmar(animal.getFotoObjeto());

                animal.setFotoObjeto(novaFoto);
                // O identificador na URL evita que o navegador mostre a foto antiga em cache.
                animal.setFotoUrl("/api/animais/" + id + "/foto?v=" + UUID.nameUUIDFromBytes(novaFoto.getBytes()));

                return AnimalMapper.toResponse(animal);
            });
        } catch (RuntimeException e) {
            // Sem a referência no banco, o arquivo enviado ficaria órfão.
            minioService.remover(novaFoto);
            throw e;
        }
    }

    // REMOVER FOTO
    @Transactional
    public AnimalResponseDTO removerFoto(Long id) {

        Animal animal = buscarAnimalComTrava(id);
        String foto = animal.getFotoObjeto();

        if (foto == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "O animal não possui foto enviada"
            );
        }

        animal.setFotoObjeto(null);
        animal.setFotoUrl(null);

        removerFotoAposConfirmar(foto);

        return AnimalMapper.toResponse(animal);
    }

    // ABRIR FOTO
    public MinioService.Arquivo abrirFoto(Long id) {

        Animal animal = buscarAnimal(id);

        if (animal.getFotoObjeto() == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "O animal não possui foto enviada"
            );
        }

        return minioService.abrir(animal.getFotoObjeto());
    }

    private Animal buscarAnimalComTrava(Long id) {
        return animalRepository.buscarComTrava(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado"
                ));
    }

    private Animal buscarAnimal(Long id) {
        return animalRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Animal não encontrado"
                ));
    }

    // BUSCAR O ABRIGO PARA ASSOCIAR AO ANIMAL
    private Abrigo buscarAbrigo(Long idAbrigo) {

        if (idAbrigo == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O abrigo é obrigatório"
            );
        }

        return abrigoRepository.findById(idAbrigo)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));
    }

    private void alterarStatus(Animal animal, StatusAnimal novoStatus) {

        // Enquanto houver adoção aprovada, o animal só volta a ficar disponível ao desfazê-la.
        if (novoStatus == StatusAnimal.DISPONIVEL
                && adocaoRepository.existsByAnimalIdAndStatus(animal.getId(), StatusAdocao.APROVADA)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O animal possui uma adoção aprovada"
            );
        }

        // Marcado como adotado fora do sistema, as solicitações em aberto deixam de fazer sentido.
        if (novoStatus == StatusAnimal.ADOTADO) {
            adocaoService.recusarPendentes(animal.getId(), null);
        }

        animal.setStatus(novoStatus);
    }

    private void removerFotoAposConfirmar(String foto) {
        if (foto == null) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                minioService.remover(foto);
            }
        });
    }

    private Specification<Animal> filtro(StatusAnimal status, String nome, String especie) {
        return (raiz, consulta, cb) -> {
            List<Predicate> criterios = new ArrayList<>();

            if (status != null) {
                criterios.add(cb.equal(raiz.get("status"), status));
            }

            if (nome != null && !nome.isBlank()) {
                String padrao = "%" + escaparCuringas(nome.trim().toLowerCase(Locale.ROOT)) + "%";
                criterios.add(cb.like(cb.lower(raiz.get("nome")), padrao, '\\'));
            }

            if (especie != null && !especie.isBlank()) {
                criterios.add(cb.equal(cb.lower(raiz.get("especie")), especie.trim().toLowerCase(Locale.ROOT)));
            }

            return cb.and(criterios.toArray(Predicate[]::new));
        };
    }

    private String escaparCuringas(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private StatusAnimal converterStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }

        try {
            return StatusAnimal.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status inválido. Use DISPONIVEL ou ADOTADO"
            );
        }
    }

    private Sort converterOrdem(String ordem) {
        if (ordem == null || ordem.isBlank() || "recentes".equalsIgnoreCase(ordem)) {
            return Sort.by(Sort.Direction.DESC, "id");
        }

        if ("nome".equalsIgnoreCase(ordem)) {
            return Sort.by("nome").and(Sort.by("id"));
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Ordem inválida. Use recentes ou nome"
        );
    }

    // VALIDAÇÕES
    private void validarDadosAnimal(AnimalRequestDTO dto) {

        if (dto.nome() == null || dto.nome().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Nome do animal é obrigatório"
            );
        }

        if (dto.especie() == null || dto.especie().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Espécie do animal é obrigatória"
            );
        }

        if (dto.idade() == null || dto.idade() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idade do animal deve ser válida"
            );
        }

        int idadeMaxima = dto.unidadeIdade() == UnidadeIdade.MESES ? IDADE_MAXIMA_ANOS * 12 : IDADE_MAXIMA_ANOS;

        if (dto.idade() > idadeMaxima) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A idade do animal não pode passar de " + IDADE_MAXIMA_ANOS + " anos"
            );
        }
    }
}
