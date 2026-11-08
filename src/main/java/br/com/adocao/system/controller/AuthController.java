package br.com.adocao.system.controller;

import br.com.adocao.system.docs.AuthControllerDoc;
import br.com.adocao.system.dto.EsqueciSenhaRequestDTO;
import br.com.adocao.system.dto.LoginRequestDTO;
import br.com.adocao.system.dto.RedefinirSenhaRequestDTO;
import br.com.adocao.system.dto.SessaoResponseDTO;
import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.security.CookieSessao;
import br.com.adocao.system.security.JwtService;
import br.com.adocao.system.service.AuthService;
import br.com.adocao.system.service.RecuperacaoSenhaService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@AllArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AuthController implements AuthControllerDoc {

    private final AuthService authService;
    private final CookieSessao cookieSessao;
    private final JwtService jwtService;
    private final RecuperacaoSenhaService recuperacaoSenhaService;

    @Override
    @PostMapping("/login")
    public SessaoResponseDTO login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletResponse response) {

        Usuario usuario = authService.validarCredenciais(dto);
        cookieSessao.emitir(response, usuario);

        return new SessaoResponseDTO(
                true,
                usuario.getId(),
                usuario.getNome(),
                usuario.getPerfil(),
                Instant.now().plus(jwtService.validade())
        );
    }

    @Override
    @PostMapping("/esqueci-senha")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void esqueciSenha(@Valid @RequestBody EsqueciSenhaRequestDTO dto) {
        recuperacaoSenhaService.solicitar(dto.email());
    }

    @Override
    @PostMapping("/redefinir-senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void redefinirSenha(@Valid @RequestBody RedefinirSenhaRequestDTO dto) {
        recuperacaoSenhaService.redefinir(dto);
    }

    @Override
    @GetMapping("/sessao")
    public SessaoResponseDTO sessao() {
        return authService.sessaoAtual();
    }

    @Override
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse response) {
        cookieSessao.limpar(response);
    }
}
