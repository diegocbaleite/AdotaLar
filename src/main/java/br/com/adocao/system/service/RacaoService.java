package br.com.adocao.system.service;

import br.com.adocao.system.dto.DoacaoRacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoRacaoResponseDTO;
import br.com.adocao.system.dto.NecessidadeRacaoDTO;
import br.com.adocao.system.dto.NecessidadeRacaoRequestDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.enums.StatusDoacaoRacao;
import br.com.adocao.system.model.Abrigo;
import br.com.adocao.system.model.DoacaoRacao;
import br.com.adocao.system.model.NecessidadeRacao;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.DoacaoRacaoRepository;
import br.com.adocao.system.repository.NecessidadeRacaoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

@AllArgsConstructor
@Service
public class RacaoService {

    private final NecessidadeRacaoRepository necessidadeRepository;
    private final DoacaoRacaoRepository doacaoRepository;
    private final AbrigoRepository abrigoRepository;

    public List<NecessidadeRacaoDTO> listarNecessidades(boolean incluirEncerradas) {
        return necessidadeRepository.listarComTotais(incluirEncerradas);
    }

    public void criarNecessidade(NecessidadeRacaoRequestDTO dto) {

        Abrigo abrigo = abrigoRepository.findById(dto.idAbrigo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));

        NecessidadeRacao necessidade = new NecessidadeRacao();
        necessidade.setAbrigo(abrigo);
        necessidade.setDescricao(dto.descricao().trim());
        necessidade.setMetaKg(dto.metaKg());

        necessidadeRepository.save(necessidade);
    }

    // As promessas já feitas continuam valendo: o abrigo ainda pode receber o que foi combinado.
    public void encerrarNecessidade(Long id) {

        NecessidadeRacao necessidade = buscarNecessidade(id);

        if (!necessidade.getAtiva()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta campanha já foi encerrada");
        }

        necessidade.setAtiva(false);
        necessidadeRepository.save(necessidade);
    }

    // PROMETER: ABERTO A QUALQUER PESSOA, COM OU SEM CONTA
    @Transactional
    public DoacaoRacaoRegistradaDTO prometer(DoacaoRacaoRequestDTO dto) {

        NecessidadeRacao necessidade = buscarNecessidade(dto.idNecessidade());

        if (!necessidade.getAtiva()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta campanha já foi encerrada");
        }

        DoacaoRacao doacao = new DoacaoRacao();
        doacao.setNecessidade(necessidade);
        doacao.setNomeDoador(dto.nomeDoador().trim());
        doacao.setContato(dto.contato().trim());
        doacao.setQuantidadeKg(dto.quantidadeKg());
        doacao.setDataEntrega(dto.dataEntrega());

        DoacaoRacao salva = doacaoRepository.save(doacao);
        Abrigo abrigo = necessidade.getAbrigo();

        return new DoacaoRacaoRegistradaDTO(
                salva.getId(),
                abrigo.getNome(),
                abrigo.getEndereco(),
                abrigo.getTelefone(),
                necessidade.getDescricao(),
                salva.getQuantidadeKg()
        );
    }

    public PaginaDTO<DoacaoRacaoResponseDTO> listarDoacoes(String status, int page, int size) {

        Pageable pageable = Paginacao.criar(page, size, Sort.by(Sort.Direction.DESC, "id"));

        Page<DoacaoRacao> pagina = status == null || status.isBlank()
                ? doacaoRepository.findAll(pageable)
                : doacaoRepository.findByStatus(converterStatus(status), pageable);

        return PaginaDTO.de(pagina, this::paraResposta);
    }

    // RECEBER OU CANCELAR: SÓ A PARTIR DE PROMETIDA
    @Transactional
    public DoacaoRacaoResponseDTO decidir(Long id, StatusDoacaoRacao novoStatus) {

        DoacaoRacao doacao = doacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doação de ração não encontrada"
                ));

        if (doacao.getStatus() != StatusDoacaoRacao.PROMETIDA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta doação já foi analisada");
        }

        doacao.setStatus(novoStatus);

        return paraResposta(doacao);
    }

    private NecessidadeRacao buscarNecessidade(Long id) {
        return necessidadeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Campanha não encontrada"
                ));
    }

    private DoacaoRacaoResponseDTO paraResposta(DoacaoRacao doacao) {
        NecessidadeRacao necessidade = doacao.getNecessidade();

        return new DoacaoRacaoResponseDTO(
                doacao.getId(),
                necessidade.getAbrigo().getNome(),
                necessidade.getDescricao(),
                doacao.getNomeDoador(),
                doacao.getContato(),
                doacao.getQuantidadeKg(),
                doacao.getDataEntrega(),
                doacao.getStatus()
        );
    }

    private StatusDoacaoRacao converterStatus(String status) {
        try {
            return StatusDoacaoRacao.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status de doação inválido");
        }
    }
}
