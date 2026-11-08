package br.com.adocao.system.controller;

import br.com.adocao.system.docs.DoacaoControllerDoc;
import br.com.adocao.system.dto.DoacaoRegistradaDTO;
import br.com.adocao.system.dto.DoacaoRequestDTO;
import br.com.adocao.system.dto.DoacaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.enums.StatusDoacao;
import br.com.adocao.system.service.DoacaoService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// POST /api/doacoes é público; as rotas /api/admin/** exigem o perfil ADMIN na configuração de segurança.
@AllArgsConstructor
@RestController
@RequestMapping("/api")
public class DoacaoController implements DoacaoControllerDoc {

    private final DoacaoService doacaoService;

    @Override
    @PostMapping("/doacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public DoacaoRegistradaDTO informar(@Valid @RequestBody DoacaoRequestDTO dto) {
        return doacaoService.informar(dto);
    }

    @Override
    @GetMapping("/admin/doacoes")
    public PaginaDTO<DoacaoResponseDTO> listar(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return doacaoService.listar(status, page, size);
    }

    @Override
    @PatchMapping("/admin/doacoes/{id}/confirmar")
    public DoacaoResponseDTO confirmar(@PathVariable Long id) {
        return doacaoService.decidir(id, StatusDoacao.CONFIRMADA);
    }

    @Override
    @PatchMapping("/admin/doacoes/{id}/cancelar")
    public DoacaoResponseDTO cancelar(@PathVariable Long id) {
        return doacaoService.decidir(id, StatusDoacao.CANCELADA);
    }
}
