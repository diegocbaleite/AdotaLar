package br.com.adocao.system.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Component
public class UsuarioAutenticado {

    public boolean autenticado() {
        Authentication autenticacao = autenticacao();
        return autenticacao != null && !(autenticacao instanceof AnonymousAuthenticationToken);
    }

    public Long id() {
        return Long.valueOf(autenticacao().getName());
    }

    public Instant expiraEm() {
        return (Instant) autenticacao().getDetails();
    }

    public boolean isAdmin() {
        return autenticacao().getAuthorities()
                .stream()
                .anyMatch(perfil -> "ROLE_ADMIN".equals(perfil.getAuthority()));
    }

    public void exigirProprioOuAdmin(Long idUsuario) {
        if (!isAdmin() && !id().equals(idUsuario)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acesso negado");
        }
    }

    private Authentication autenticacao() {
        return SecurityContextHolder.getContext().getAuthentication();
    }
}
