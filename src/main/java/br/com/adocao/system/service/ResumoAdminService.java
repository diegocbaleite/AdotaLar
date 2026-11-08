package br.com.adocao.system.service;

import br.com.adocao.system.dto.ResumoAdminDTO;
import br.com.adocao.system.enums.StatusAdocao;
import br.com.adocao.system.enums.StatusAnimal;
import br.com.adocao.system.enums.StatusDoacao;
import br.com.adocao.system.enums.StatusDoacaoRacao;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.AdocaoRepository;
import br.com.adocao.system.repository.AnimalRepository;
import br.com.adocao.system.repository.DoacaoRacaoRepository;
import br.com.adocao.system.repository.DoacaoRepository;
import br.com.adocao.system.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
public class ResumoAdminService {

    private final AdocaoRepository adocaoRepository;
    private final AnimalRepository animalRepository;
    private final AbrigoRepository abrigoRepository;
    private final UsuarioRepository usuarioRepository;
    private final DoacaoRepository doacaoRepository;
    private final DoacaoRacaoRepository doacaoRacaoRepository;

    @Transactional
    public ResumoAdminDTO calcular() {
        return new ResumoAdminDTO(
                adocaoRepository.countByStatus(StatusAdocao.PENDENTE),
                adocaoRepository.countByStatus(StatusAdocao.APROVADA),
                animalRepository.countByStatus(StatusAnimal.DISPONIVEL),
                animalRepository.countByStatus(StatusAnimal.ADOTADO),
                abrigoRepository.count(),
                usuarioRepository.countByAtivo(true),
                usuarioRepository.countByAtivo(false),
                doacaoRepository.countByStatus(StatusDoacao.INFORMADA),
                doacaoRepository.somarPorStatus(StatusDoacao.CONFIRMADA),
                doacaoRacaoRepository.countByStatus(StatusDoacaoRacao.PROMETIDA),
                doacaoRacaoRepository.somarKgPorStatus(StatusDoacaoRacao.RECEBIDA)
        );
    }
}
