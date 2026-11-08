package br.com.adocao.system.service;

import br.com.adocao.system.dto.DoacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.enums.StatusDoacao;
import br.com.adocao.system.model.Abrigo;
import br.com.adocao.system.model.Doacao;
import br.com.adocao.system.repository.AbrigoRepository;
import br.com.adocao.system.repository.DoacaoRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@AllArgsConstructor
@Service
public class DoacaoService {

    private final DoacaoRepository doacaoRepository;
    private final AbrigoRepository abrigoRepository;

    // INFORMAR: ABERTO A QUALQUER PESSOA, COM OU SEM CONTA
    public DoacaoRegistradaDTO informar(DoacaoRequestDTO dto) {

        Abrigo abrigo = abrigoRepository.findById(dto.idAbrigo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Abrigo não encontrado"
                ));

        if (abrigo.getChavePix() == null || abrigo.getChavePix().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este abrigo ainda não recebe doações pelo site"
            );
        }

        Doacao doacao = new Doacao();
        doacao.setAbrigo(abrigo);
        doacao.setValor(dto.valor());
        doacao.setNomeDoador(textoOuNulo(dto.nomeDoador()));
        doacao.setEmailDoador(textoOuNulo(dto.emailDoador()));
        doacao.setMensagem(textoOuNulo(dto.mensagem()));

        Doacao salva = doacaoRepository.save(doacao);

        return new DoacaoRegistradaDTO(salva.getId(), abrigo.getNome(), abrigo.getChavePix(), salva.getValor());
    }

    // LISTAR
    public PaginaDTO<DoacaoResponseDTO> listar(String status, int page, int size) {

        Pageable pageable = Paginacao.criar(page, size, Sort.by(Sort.Direction.DESC, "id"));

        Page<Doacao> pagina = status == null || status.isBlank()
                ? doacaoRepository.findAll(pageable)
                : doacaoRepository.findByStatus(converterStatus(status), pageable);

        return PaginaDTO.de(pagina, this::paraResposta);
    }

    // CONFIRMAR RECEBIMENTO OU CANCELAR: SÓ A PARTIR DE INFORMADA
    @Transactional
    public DoacaoResponseDTO decidir(Long id, StatusDoacao novoStatus) {

        Doacao doacao = doacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Doação não encontrada"
                ));

        if (doacao.getStatus() != StatusDoacao.INFORMADA) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta doação já foi analisada"
            );
        }

        doacao.setStatus(novoStatus);

        return paraResposta(doacao);
    }

    private DoacaoResponseDTO paraResposta(Doacao doacao) {
        return new DoacaoResponseDTO(
                doacao.getId(),
                doacao.getAbrigo().getNome(),
                doacao.getNomeDoador(),
                doacao.getEmailDoador(),
                doacao.getValor(),
                doacao.getMensagem(),
                doacao.getStatus(),
                doacao.getDataDoacao()
        );
    }

    private String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private StatusDoacao converterStatus(String status) {
        try {
            return StatusDoacao.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status de doação inválido");
        }
    }
}
