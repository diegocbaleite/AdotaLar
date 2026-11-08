package br.com.adocao.system.security;

import br.com.adocao.system.model.Usuario;
import br.com.adocao.system.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

// Registrado apenas na cadeia do Spring Security; por isso não é um @Component.
class SessaoFilter extends OncePerRequestFilter {

    private final CookieSessao cookieSessao;
    private final JwtDecoder jwtDecoder;
    private final UsuarioRepository usuarioRepository;

    SessaoFilter(CookieSessao cookieSessao, JwtDecoder jwtDecoder, UsuarioRepository usuarioRepository) {
        this.cookieSessao = cookieSessao;
        this.jwtDecoder = jwtDecoder;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {

        cookieSessao.ler(request).ifPresent(token -> {
            if (!autenticar(token)) {
                // Sessão inválida vira visitante: rotas públicas seguem funcionando e as protegidas dão 401.
                cookieSessao.limpar(response);
            }
        });

        chain.doFilter(request, response);
    }

    private boolean autenticar(String token) {
        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(token);
        } catch (JwtException e) {
            return false;
        }

        Optional<Usuario> usuario = buscarUsuario(jwt);
        if (usuario.isEmpty()) {
            return false;
        }

        UsernamePasswordAuthenticationToken autenticacao = new UsernamePasswordAuthenticationToken(
                jwt.getSubject(),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.get().getPerfil().name()))
        );
        autenticacao.setDetails(jwt.getExpiresAt());
        SecurityContextHolder.getContext().setAuthentication(autenticacao);
        return true;
    }

    private Optional<Usuario> buscarUsuario(Jwt jwt) {
        Number versao = jwt.getClaim(JwtService.CLAIM_VERSAO);

        try {
            return usuarioRepository.findById(Long.valueOf(jwt.getSubject()))
                    .filter(Usuario::getAtivo)
                    .filter(usuario -> versao != null && usuario.getSessaoVersao() == versao.intValue());
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
