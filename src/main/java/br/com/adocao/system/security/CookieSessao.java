package br.com.adocao.system.security;

import br.com.adocao.system.model.Usuario;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

@Component
public class CookieSessao {

    static final String NOME = "adocao_sessao";

    private final JwtService jwtService;
    private final boolean secure;

    public CookieSessao(JwtService jwtService, @Value("${sessao.cookie-secure}") boolean secure) {
        this.jwtService = jwtService;
        this.secure = secure;
    }

    public void emitir(HttpServletResponse response, Usuario usuario) {
        escrever(response, jwtService.gerarToken(usuario), jwtService.validade());
    }

    public void limpar(HttpServletResponse response) {
        escrever(response, "", Duration.ZERO);
    }

    public Optional<String> ler(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> NOME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    private void escrever(HttpServletResponse response, String valor, Duration duracao) {
        ResponseCookie cookie = ResponseCookie.from(NOME, valor)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(duracao)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
