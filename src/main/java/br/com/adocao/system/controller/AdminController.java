package br.com.adocao.system.controller;

import br.com.adocao.system.docs.AdminControllerDoc;
import br.com.adocao.system.dto.AdocaoResponseDTO;
import br.com.adocao.system.dto.PaginaDTO;
import br.com.adocao.system.dto.ResumoAdminDTO;
import br.com.adocao.system.dto.UsuarioAdminRequestDTO;
import br.com.adocao.system.dto.UsuarioResponseDTO;
import br.com.adocao.system.service.AdocaoService;
import br.com.adocao.system.service.ResumoAdminService;
import br.com.adocao.system.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;

// O acesso é restrito ao perfil ADMIN na configuração de segurança (/api/admin/**).
@AllArgsConstructor
@RestController
@RequestMapping("/api/admin")
public class AdminController implements AdminControllerDoc {

    private final ResumoAdminService resumoAdminService;
    private final AdocaoService adocaoService;
    private final UsuarioService usuarioService;

    @Override
    @GetMapping("/resumo")
    public ResumoAdminDTO resumo() {
        return resumoAdminService.calcular();
    }

    @Override
    @GetMapping("/adocoes")
    public PaginaDTO<AdocaoResponseDTO> listarAdocoes(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return adocaoService.listarPaginado(status, page, size);
    }

    @Override
    @PutMapping("/usuarios/{id}")
    public UsuarioResponseDTO atualizarUsuario(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioAdminRequestDTO dto) {

        return usuarioService.atualizarComoAdmin(id, dto);
    }
}
