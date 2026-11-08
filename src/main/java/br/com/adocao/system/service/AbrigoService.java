package br.com.adocao.system.service;

import br.com.adocao.system.dto.AbrigoRequestDTO;
import br.com.adocao.system.dto.AbrigoResponseDTO;
import br.com.adocao.system.mapper.AbrigoMapper;
import br.com.adocao.system.model.Abrigo;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.DoacaoRepository;
import br.com.adocao.system.repository.NecessidadeRacaoRepository;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@AllArgsConstructor
@Service
public class AbrigoService {

    private final AbrigoRepository abrigoRepository;
    private final AnimalRepository animalRepository;
    private final DoacaoRepository doacaoRepository;
    private final NecessidadeRacaoRepository necessidadeRepository;

    // BUSCAR POR ID
    public AbrigoResponseDTO buscar(Long id) {

        Abrigo abrigo = abrigoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));

        return AbrigoMapper.toResponse(abrigo);
    }

    // CRIAR
    public AbrigoResponseDTO criar(AbrigoRequestDTO dto) {

        if (abrigoRepository.existsByNome(dto.nome())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um abrigo com este nome"
            );
        }

        Abrigo abrigo = AbrigoMapper.toEntity(dto);

        Abrigo salvo = abrigoRepository.save(abrigo);

        return AbrigoMapper.toResponse(salvo);
    }

    // LISTAR
    public List<AbrigoResponseDTO> listar() {

        return abrigoRepository.findAllByOrderByNome()
                .stream()
                .map(AbrigoMapper::toResponse)
                .toList();
    }

    // BUSCAR POR NOME
    public List<AbrigoResponseDTO> buscarPorNome(String nome) {

        return abrigoRepository.findByNomeContainingIgnoreCaseOrderByNome(nome)
                .stream()
                .map(AbrigoMapper::toResponse)
                .toList();
    }

    // ATUALIZAR
    public AbrigoResponseDTO atualizar(
            Long id,
            AbrigoRequestDTO dto
    ) {

        Abrigo abrigo = abrigoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));

        if (!abrigo.getNome().equals(dto.nome())
                && abrigoRepository.existsByNome(dto.nome())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um abrigo com este nome"
            );
        }

        abrigo.setNome(dto.nome());
        abrigo.setTelefone(dto.telefone());
        abrigo.setEndereco(dto.endereco());
        abrigo.setEmail(dto.email());
        abrigo.setChavePix(dto.chavePix());

        Abrigo atualizado = abrigoRepository.save(abrigo);

        return AbrigoMapper.toResponse(atualizado);
    }

    // EXCLUIR
    public void deletar(Long id) {

        Abrigo abrigo = abrigoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));

        if (animalRepository.existsByAbrigoIdAbrigo(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O abrigo possui animais vinculados"
            );
        }

        if (doacaoRepository.existsByAbrigoIdAbrigo(id) || necessidadeRepository.existsByAbrigoIdAbrigo(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O abrigo possui doações registradas"
            );
        }

        abrigoRepository.delete(abrigo);
    }
}