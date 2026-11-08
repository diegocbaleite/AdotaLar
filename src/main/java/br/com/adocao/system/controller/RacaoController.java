package br.com.adocao.system.controller;

import br.com.adocao.system.docs.RacaoControllerDoc;
import br.com.adocao.system.dto.DoacaoRacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoRacaoResponseDTO;
import br.com.adocao.system.dto.NecessidadeRacaoDTO;
import br.com.adocao.system.dto.NecessidadeRacaoRequestDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.enums.StatusDoacaoRacao;
import br.com.adocao.system.service.RacaoService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// /api/racao/** tem leitura e promessa públicas; /api/admin/** exige o perfil ADMIN na configuração de segurança.
@AllArgsConstructor
@RestController
@RequestMapping("/api")
public class RacaoController implements RacaoControllerDoc {

    private final RacaoService racaoService;

    @Override
    @GetMapping("/racao/necessidades")
    public List<NecessidadeRacaoDTO> listarAtivas() {
        return racaoService.listarNecessidades(false);
    }

    @Override
    @PostMapping("/racao/doacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public DoacaoRacaoRegistradaDTO prometer(@Valid @RequestBody DoacaoRacaoRequestDTO dto) {
        return racaoService.prometer(dto);
    }

    @Override
    @GetMapping("/admin/racao/necessidades")
    public List<NecessidadeRacaoDTO> listarTodas() {
        return racaoService.listarNecessidades(true);
    }

    @Override
    @PostMapping("/admin/racao/necessidades")
    @ResponseStatus(HttpStatus.CREATED)
    public void criar(@Valid @RequestBody NecessidadeRacaoRequestDTO dto) {
        racaoService.criarNecessidade(dto);
    }

    @Override
    @PatchMapping("/admin/racao/necessidades/{id}/encerrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void encerrar(@PathVariable Long id) {
        racaoService.encerrarNecessidade(id);
    }

    @Override
    @GetMapping("/admin/racao/doacoes")
    public PaginaDTO<DoacaoRacaoResponseDTO> listarDoacoes(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return racaoService.listarDoacoes(status, page, size);
    }

    @Override
    @PatchMapping("/admin/racao/doacoes/{id}/receber")
    public DoacaoRacaoResponseDTO receber(@PathVariable Long id) {
        return racaoService.decidir(id, StatusDoacaoRacao.RECEBIDA);
    }

    @Override
    @PatchMapping("/admin/racao/doacoes/{id}/cancelar")
    public DoacaoRacaoResponseDTO cancelar(@PathVariable Long id) {
        return racaoService.decidir(id, StatusDoacaoRacao.CANCELADA);
    }
}
